package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.merchant.MerchantPortalProfileResponse;
import com.belajar.bnirevive.dto.merchant.MerchantPortalTransactionResponse;
import com.belajar.bnirevive.dto.simulation.MerchantPortalTransactionRequest;
import com.belajar.bnirevive.dto.simulation.QrisCodeResponse;
import com.belajar.bnirevive.dto.simulation.SimulatedTransactionResponse;
import com.belajar.bnirevive.service.impl.MerchantPortalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/merchant-portal")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MERCHANT')")
public class MerchantPortalController {
    private final MerchantPortalService portalService;

    @GetMapping("/profile")
    public MerchantPortalProfileResponse profile() {
        return portalService.profile();
    }

    @GetMapping("/transactions")
    public Page<MerchantPortalTransactionResponse> transactions(
            @PageableDefault(size = 20) Pageable pageable) {
        return portalService.transactions(pageable);
    }

    @GetMapping("/qris-code")
    public QrisCodeResponse qrisCode() {
        return portalService.qrisCode();
    }

    @PostMapping("/simulate-transaction")
    @ResponseStatus(HttpStatus.CREATED)
    public SimulatedTransactionResponse simulate(
            @RequestBody @Valid MerchantPortalTransactionRequest request) {
        return portalService.simulate(request);
    }
}
