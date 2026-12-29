package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.projection.*;
import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.service.interfaces.ReactivationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/reactivations")
@RequiredArgsConstructor
public class ReactivationController {

    private final ReactivationService reactivationService;

    /**
     * GET /api/reactivations?status=&branchId=&page=
     * List follow-up (monitor) — B3.6
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public Page<ReactivationHistoryProjection> list(
            @RequestParam(required = false) ReactivationStatus status,
            @RequestParam(required = false) Long branchId,
            @PageableDefault(size = 20) Pageable pageable) {
        return reactivationService.getReactivation(status, branchId, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public ReactivationResponse detail(@PathVariable Long id) {
        return reactivationService.getById(id);
    }

    /**
     * POST /api/reactivations
     * Ambil tugas (PENDING) — B3.6
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ReactivationResponse> create(
            @RequestBody @Valid ReactivationCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reactivationService.submitReactivation(request));
    }

    /**
     * PUT /api/reactivations/{id}
     * Update status/action/jadwal — B3.6
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ReactivationResponse update(
            @PathVariable Long id,
            @RequestBody @Valid ReactivationUpdateRequest request) {
        return reactivationService.updateStatusFollowUp(id, request);
    }
}
