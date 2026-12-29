package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.simulation.SimulateTransactionRequest;
import com.belajar.bnirevive.dto.simulation.SimulatedTransactionResponse;
import com.belajar.bnirevive.dto.simulation.QrisCodeResponse;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.QrisTransaction;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.repository.QrisTransactionRepository;
import com.belajar.bnirevive.security.AuthorizationService;
import com.belajar.bnirevive.security.CurrentPrincipal;
import com.belajar.bnirevive.security.MerchantPrincipal;
import com.belajar.bnirevive.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Log4j2
public class SimulationService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    private final MerchantRepository merchantRepository;
    private final QrisTransactionRepository transactionRepository;
    private final AuthorizationService authorizationService;

    @Transactional(readOnly = true)
    public QrisCodeResponse qrisCode(Long merchantId) {
        Merchant merchant = findMerchant(merchantId);
        assertSimulationAccess(merchant);
        String code = "QRIS-SIM-" + merchant.getMerchantCode() + "-" + UUID.randomUUID()
                .toString().replace("-", "").substring(0, 12).toUpperCase();
        return new QrisCodeResponse(merchant.getMerchantId(), merchant.getMerchantCode(), code);
    }

    @Transactional
    public SimulatedTransactionResponse simulate(SimulateTransactionRequest request) {
        Object principal = CurrentPrincipal.principal();
        Long merchantId;
        if (principal instanceof MerchantPrincipal merchantPrincipal) {
            merchantId = merchantPrincipal.merchantId();
        } else {
            merchantId = request.merchantId();
            if (merchantId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "merchantId wajib diisi");
            }
        }
        Merchant merchant = findMerchantForUpdate(merchantId);
        assertSimulationAccess(merchant);
        return persistTransaction(merchant, request.transactionAmount(), request.transactionStatus(), request.transactionAt());
    }

    @Transactional
    public SimulatedTransactionResponse simulateForCurrentMerchant(
            java.math.BigDecimal amount, String status, LocalDateTime transactionAt) {
        MerchantPrincipal principal = CurrentPrincipal.merchant();
        Merchant merchant = findMerchantForUpdate(principal.merchantId());
        return persistTransaction(merchant, amount, status, transactionAt);
    }

    private SimulatedTransactionResponse persistTransaction(Merchant merchant,
            java.math.BigDecimal amount, String status, LocalDateTime transactionAt) {
        String normalizedStatus = status == null ? "" : status.trim().toUpperCase();
        if (!"SUCCESS".equals(normalizedStatus) && !"FAILED".equals(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "transactionStatus hanya boleh SUCCESS atau FAILED");
        }
        if (amount == null || amount.signum() < 0 || amount.scale() > 2 || amount.precision() > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "transactionAmount harus non-negatif dengan maksimum 2 desimal");
        }

        QrisTransaction transaction = new QrisTransaction();
        transaction.setMerchant(merchant);
        transaction.setTransactionRef("SIM-" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
        transaction.setTransactionAmount(amount);
        transaction.setTransactionStatus(normalizedStatus);
        transaction.setTransactionAt(transactionAt != null ? transactionAt : LocalDateTime.now(ZONE));
        transaction.setChannel("SIMULATION");
        QrisTransaction saved = transactionRepository.save(transaction);

        if ("SUCCESS".equals(normalizedStatus)
                && (merchant.getLastSuccessTransactionAt() == null
                || transaction.getTransactionAt().isAfter(merchant.getLastSuccessTransactionAt()))) {
            merchant.setLastSuccessTransactionAt(transaction.getTransactionAt());
            merchantRepository.save(merchant);
        }

        log.info("event=SIMULATED_TRANSACTION_CREATED merchant_id={} transaction_id={} transaction_status={}",
                merchant.getMerchantId(), saved.getId(), normalizedStatus);
        return SimulatedTransactionResponse.from(saved);
    }

    private Merchant findMerchant(Long merchantId) {
        return merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant tidak ditemukan"));
    }

    private Merchant findMerchantForUpdate(Long merchantId) {
        return merchantRepository.findByIdForUpdate(merchantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant tidak ditemukan"));
    }

    private void assertSimulationAccess(Merchant merchant) {
        Object principal = CurrentPrincipal.principal();
        if (principal instanceof UserPrincipal user) {
            if (!user.isAdmin() && !"OFFICER".equals(user.role())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role tidak boleh melakukan simulasi");
            }
            authorizationService.assertEmployeeCanAccessMerchant(merchant);
            return;
        }
        if (principal instanceof MerchantPrincipal merchantPrincipal
                && merchantPrincipal.merchantId().equals(merchant.getMerchantId())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akses simulasi ditolak");
    }
}
