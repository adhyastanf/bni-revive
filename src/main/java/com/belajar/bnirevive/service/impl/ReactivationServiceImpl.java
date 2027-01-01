package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.*;
import com.belajar.bnirevive.entity.*;
import com.belajar.bnirevive.repository.EmployeeRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.repository.ReactivationRepository;
import com.belajar.bnirevive.service.interfaces.ReactivationService;
import com.belajar.bnirevive.utils.ReactivationStatusRules;
import com.belajar.bnirevive.security.AuthorizationService;
import com.belajar.bnirevive.security.CurrentPrincipal;
import com.belajar.bnirevive.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;


@Service
@RequiredArgsConstructor
@Log4j2
public class ReactivationServiceImpl implements ReactivationService {

    private final Clock clock;
    private final ReactivationRepository reactivationRepository;
    private final MerchantRepository merchantRepository;
    private final EmployeeRepository employeeRepository;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional(readOnly = true)
    public Page<MerchantReactivationProjection> getHistoryReactivationMerchant(Long merchantId, Pageable pageable) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Merchant tidak ditemukan"));
        authorizationService.assertEmployeeCanAccessMerchant(merchant);

        return reactivationRepository.findByMerchantId(merchant.getMerchantId(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReactivationHistoryProjection> getReactivation(ReactivationStatus status, Long branchId, Pageable pageable) {
        String normalizeStatus = status != null ? String.valueOf(status) : null;
        return reactivationRepository.getHistoryReactivation(normalizeStatus,
                authorizationService.resolveBranchId(branchId), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public ReactivationResponse getById(Long reactivationId) {
        Reactivation reactivation = reactivationRepository.findById(reactivationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reactivation tidak ditemukan"));
        authorizationService.assertEmployeeCanAccessMerchant(reactivation.getMerchant());
        return ReactivationResponse.toDto(reactivation);
    }

    @Override
    @Transactional
    public ReactivationResponse updateStatusFollowUp(Long reactivationId, ReactivationUpdateRequest request) {
        Reactivation reactivation = reactivationRepository.findById(reactivationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Reactivation tidak ditemukan"));

        ReactivationStatus newStatus = request.status();
        ReactivationStatus currentStatus = reactivation.getStatus();
        UserPrincipal currentUser = CurrentPrincipal.employee();
        authorizationService.assertEmployeeCanAccessMerchant(reactivation.getMerchant());
        if (!currentUser.isAdmin() && (reactivation.getEmployee() == null
                || !currentUser.employeeId().equals(reactivation.getEmployee().getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "OFFICER hanya dapat mengubah follow-up miliknya");
        }

        boolean statusChanged = newStatus != null && newStatus != currentStatus;

        if (statusChanged){
            if(!ReactivationStatusRules.isAllowed(currentStatus, newStatus)){
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Transisi " + currentStatus + " -> " + newStatus + " tidak diizinkan");
            }

            if(newStatus.equals(ReactivationStatus.CANCELLED)){
                String notes = request.notes() == null ? reactivation.getNotes() : request.notes();
                if (notes == null || notes.isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "notes wajib diisi saat CANCELLED");
                }
            }

            if(newStatus == ReactivationStatus.CONTACTED || newStatus == ReactivationStatus.COMPLETED){
                InactiveReason reason = request.inactiveReason() != null
                        ? request.inactiveReason()
                        : reactivation.getInactiveReason();
                if (reason == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "inactiveReason wajib diisi saat " + newStatus);
                }
            }
        }

        LocalDateTime now = LocalDateTime.now(clock);

        if (statusChanged) {
            reactivation.setStatus(newStatus);
            if (newStatus == ReactivationStatus.COMPLETED) {
                reactivation.setCompletedAt(now);
            }
        }

        if (request.actionTaken() != null)
            reactivation.setActionTaken(request.actionTaken());
        if (request.followUpAt() != null)
            reactivation.setFollowUpAt(request.followUpAt());
        if (request.notes() != null)
            reactivation.setNotes(request.notes());
        if (request.inactiveReason() != null)
            reactivation.setInactiveReason(request.inactiveReason());

        return ReactivationResponse.toDto(reactivationRepository.saveAndFlush(reactivation));
    }

    @Transactional
    @Override
    public ReactivationResponse submitReactivation(ReactivationCreateRequest request){
        Merchant merchant = merchantRepository.findById(request.merchantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Merchant tidak ditemukan"));

        Long pembina = merchant.getAssignedEmployee() != null
                ? merchant.getAssignedEmployee().getId()
                : null;
        UserPrincipal currentUser = CurrentPrincipal.employee();
        Long requester = currentUser.employeeId();
        authorizationService.assertEmployeeCanAccessMerchant(merchant);

        Employee employee = employeeRepository.findById(requester)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Employee tidak ditemukan"));

        if (pembina != null && !pembina.equals(requester)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Merchant sudah dibina petugas lain");
        }

        List<ReactivationStatus> reactivationActive = List.of(
                ReactivationStatus.PENDING,
                ReactivationStatus.CONTACTED,
                ReactivationStatus.SCHEDULED
        );

        boolean existsActive = reactivationRepository.existsByMerchant_MerchantIdAndStatusIn(merchant.getMerchantId(), reactivationActive);

        if(existsActive){
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Masih ada follow-up aktif untuk merchant ini");
        }

        Reactivation r = new Reactivation();
        r.setMerchant(merchant);
        r.setEmployee(employee);
        r.setInactiveReason(request.inactiveReason());
        r.setActionTaken(request.actionTaken());
        r.setFollowUpAt(request.followUpAt());
        r.setStatus(ReactivationStatus.PENDING);
        r.setNotes(request.notes());
        r.setCycleNumber(merchant.getCurrentCycleNumber());

        reactivationRepository.save(r);

        // ── 6. Update MERCHANT.assigned_employee_id kalau masih null
        if (merchant.getAssignedEmployee() == null) {
            merchant.setAssignedEmployee(employee); // managed → dirty checking
        }

        log.info("event=REACTIVATION_CREATED merchant_id={} employee_id={} reactivation_id={}",
                merchant.getMerchantId(), requester, r.getId());

        return ReactivationResponse.toDto(r);

    }
}
