package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.*;
import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.repository.WatchlistRepository;
import com.belajar.bnirevive.service.interfaces.WatchlistService;
import com.belajar.bnirevive.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WatchlistServiceImpl implements WatchlistService {
    private final WatchlistRepository watchlistRepository;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional(readOnly = true)
    public Page<WatchlistItemResponse> getWatchlist(
            ReactivationStatus followUpStatus,
            Long branchId,
            String search,
            int page,
            int size) {

        String normalizedStatus = null;
        if (followUpStatus != null) {
            try {
                normalizedStatus = followUpStatus.name().trim().toUpperCase();
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Invalid follow-up status: " + followUpStatus);
            }
        }

        Long effectiveBranchId = authorizationService.resolveBranchId(branchId);

        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<WatchlistRowProjection> rows = watchlistRepository.findWatchlist(
                effectiveBranchId, normalizedStatus, normalizedSearch, pageable);

        List<WatchlistItemResponse> content = rows.getContent().stream()
                .map(this::toDto)
                .toList();

        return new PageImpl<>(content, pageable, rows.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public WatchlistSummaryResponse getSummary(Long branchId) {

        Long scopedBranchId = authorizationService.resolveBranchId(branchId);
        List<ReactivationStatusCountProjection> raw = watchlistRepository.summarizeByFollowUpStatus(scopedBranchId);

        Map<String, Long> byStatus = new HashMap<>();
        for (ReactivationStatus s : ReactivationStatus.values()) {
            byStatus.put(s.name(), 0L);
        }

        long total = 0L;
        for (ReactivationStatusCountProjection p : raw) {
            ReactivationStatus status = p.getStatus() != null
                    ? p.getStatus()
                    : ReactivationStatus.PENDING;
            long count = p.getCount();
            byStatus.put(status.name(), count);
            total += count;
        }

        return WatchlistSummaryResponse.builder()
                .total(total)
                .byStatus(byStatus)
                .build();
    }

    // ===== Helpers =====

    private WatchlistItemResponse toDto(WatchlistRowProjection p) {
        return WatchlistItemResponse.builder()
                .merchantId(p.getMerchantId())
                .merchantCode(p.getMerchantCode())
                .merchantName(p.getMerchantName())
                .branchName(p.getBranchName())
                .categoryName(p.getCategoryName())
                .merchantStatus(p.getMerchantStatus())
                .currentCycleNumber(p.getCurrentCycleNumber())
                .inactiveDays(p.getInactiveDays())
                .assignedEmployeeId(p.getAssignedEmployeeId())
                .assignedEmployeeName(p.getAssignedEmployeeName())
                .dormantSince(p.getDormantSince())
                .followUpStatus(p.getFollowUpStatus())
                .followUpAt(p.getFollowUpAt())
                .reactivationId(p.getReactivationId())
                .build();
    }
}
