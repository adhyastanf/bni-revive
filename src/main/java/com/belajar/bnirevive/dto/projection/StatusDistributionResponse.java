package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.MerchantStatus;

public record StatusDistributionResponse(
        MerchantStatus status,
        Long count
) {}
