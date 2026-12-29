package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.MerchantStatus;

public interface StatusCountProjection {
    MerchantStatus getStatus();
    Long getCount();
}
