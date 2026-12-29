package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.merchant.MerchantPortalProfileResponse;
import com.belajar.bnirevive.dto.merchant.MerchantPortalTransactionResponse;
import com.belajar.bnirevive.dto.simulation.MerchantPortalTransactionRequest;
import com.belajar.bnirevive.dto.simulation.QrisCodeResponse;
import com.belajar.bnirevive.dto.simulation.SimulatedTransactionResponse;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.repository.QrisTransactionRepository;
import com.belajar.bnirevive.security.CurrentPrincipal;
import com.belajar.bnirevive.security.MerchantPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Log4j2
public class MerchantPortalService {
    private final MerchantRepository merchantRepository;
    private final QrisTransactionRepository transactionRepository;
    private final SimulationService simulationService;

    @Transactional(readOnly = true)
    public MerchantPortalProfileResponse profile() {
        MerchantPrincipal principal = CurrentPrincipal.merchant();
        logAccess(principal, "profile");
        Merchant merchant = findMerchant(principal);
        return MerchantPortalProfileResponse.from(merchant);
    }

    @Transactional(readOnly = true)
    public Page<MerchantPortalTransactionResponse> transactions(Pageable pageable) {
        MerchantPrincipal principal = CurrentPrincipal.merchant();
        logAccess(principal, "transactions");
        Page<MerchantPortalTransactionResponse> page = transactionRepository
                .findByMerchant_MerchantIdOrderByTransactionAtDesc(principal.merchantId(), pageable)
                .map(MerchantPortalTransactionResponse::from);
        return page;
    }

    @Transactional(readOnly = true)
    public QrisCodeResponse qrisCode() {
        MerchantPrincipal principal = CurrentPrincipal.merchant();
        logAccess(principal, "qris-code");
        Merchant merchant = findMerchant(principal);
        QrisCodeResponse response = simulationService.qrisCode(merchant.getMerchantId());
        return response;
    }

    @Transactional
    public SimulatedTransactionResponse simulate(MerchantPortalTransactionRequest request) {
        MerchantPrincipal principal = CurrentPrincipal.merchant();
        logAccess(principal, "simulate-transaction");
        SimulatedTransactionResponse response = simulationService.simulateForCurrentMerchant(
                request.transactionAmount(), request.transactionStatus(), request.transactionAt());
        return response;
    }

    private Merchant findMerchant(MerchantPrincipal principal) {
        return merchantRepository.findById(principal.merchantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Merchant tidak ditemukan"));
    }

    private void logAccess(MerchantPrincipal principal, String resource) {
        log.info("event=MERCHANT_PORTAL_ACCESS merchant_id={} username={} resource={}",
                principal.merchantId(), principal.username(), resource);
    }
}
