package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.projection.WatchlistItemResponse;
import com.belajar.bnirevive.dto.projection.WatchlistSummaryResponse;
import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.service.interfaces.WatchlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/watchlist")
@RequiredArgsConstructor
public class WatchlistController {

    private final WatchlistService watchlistService;

    /**
     * GET /api/watchlist?page=&size=&followUpStatus=&branchId=
     * Daftar merchant DORMANT prioritas + status follow-up — B3.5
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public ResponseEntity<Page<WatchlistItemResponse>> getWatchlist(
            @RequestParam(required = false) ReactivationStatus followUpStatus,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<WatchlistItemResponse> result = watchlistService.getWatchlist(
                followUpStatus, branchId, search, page, size);
        return ResponseEntity.ok(result);
    }

    /**
     * GET /api/watchlist/summary
     * Count per status follow-up — B3.5
     */
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public ResponseEntity<WatchlistSummaryResponse> getSummary(
            @RequestParam(required = false) Long branchId) {

        WatchlistSummaryResponse result = watchlistService.getSummary(branchId);
        return ResponseEntity.ok(result);
    }
}
