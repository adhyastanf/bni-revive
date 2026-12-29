package com.belajar.bnirevive.dto.projection;

public record TrendResponse(
        String month,       // "2026-12"
        Long dormantCount,
        Long reactivatedCount
) {}
