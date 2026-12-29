package com.belajar.bnirevive.dto.projection;

import java.math.BigDecimal;

public record DashboardSummaryResponse(
        Long totalMerchant,
        Long active,
        Long atRisk,
        Long inactive,
        Long dormant,
        Long neverActive,
        BigDecimal dormancyRate,
        BigDecimal reactivationSuccessRate,
        BigDecimal followUpCompletionRate,
        BigDecimal cancellationRate
) {}
