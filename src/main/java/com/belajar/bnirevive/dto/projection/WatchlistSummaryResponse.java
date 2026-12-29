package com.belajar.bnirevive.dto.projection;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WatchlistSummaryResponse {

    /** Total merchant DORMANT di scope role. */
    private Long total;

    /**
     * Count per status follow-up siklus aktif.
     * Key: PENDING, CONTACTED, SCHEDULED, COMPLETED, FAILED, CANCELLED.
     * Status yang tidak ada tetap disertakan dengan nilai 0.
     */
    private Map<String, Long> byStatus;
}
