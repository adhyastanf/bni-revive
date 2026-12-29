package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.MerchantStatus;

import java.time.LocalDateTime;

public interface MerchantLastSuccessProjection {
    Long getMerchantId();
    String getMerchantName();
    MerchantStatus getMerchantStatus();
    LocalDateTime getLastSuccessAt();
}
