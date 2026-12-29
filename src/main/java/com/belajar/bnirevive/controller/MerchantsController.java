package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.projection.MerchantDetailResponse;
import com.belajar.bnirevive.dto.projection.MerchantListProjection;
import com.belajar.bnirevive.dto.projection.MerchantReactivationProjection;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.belajar.bnirevive.service.interfaces.MerchantService;
import com.belajar.bnirevive.service.interfaces.ReactivationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/merchants")
@RequiredArgsConstructor
public class MerchantsController {

    private final MerchantService merchantService;
    private final ReactivationService reactivationService;

    /**
     * GET /api/merchants?page=&size=&status=&branchId=&categoryId=&search=
     * List paginated + filter + search — B3.3
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public Page<MerchantListProjection> getAllMerchants(
            @RequestParam(required = false) MerchantStatus status,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return merchantService.getMerchants(status, branchId, categoryId, search, pageable);
    }

    /**
     * GET /api/merchants/{id}
     * Detail + histori transaksi + riwayat dormancy + follow-up terakhir — B3.3
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public MerchantDetailResponse getMerchant(@PathVariable Long id) {
        return merchantService.getMerchantDetail(id);
    }

    @GetMapping("/{id}/reactivations")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public Page<MerchantReactivationProjection> getReactivations(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return reactivationService.getHistoryReactivationMerchant(id, pageable);
    }
}
