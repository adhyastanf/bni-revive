package com.belajar.bnirevive.service.interfaces;
import com.belajar.bnirevive.dto.projection.WatchlistItemResponse;
import com.belajar.bnirevive.dto.projection.WatchlistSummaryResponse;
import com.belajar.bnirevive.entity.ReactivationStatus;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

public interface WatchlistService {

    Page<WatchlistItemResponse> getWatchlist(
            ReactivationStatus followUpStatus,
            Long branchId,
            String search,
            int page,
            int size
    );

    WatchlistSummaryResponse getSummary(Long branchId);
}