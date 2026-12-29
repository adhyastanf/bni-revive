package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.MerchantStatus;

import java.time.LocalDateTime;

public interface MerchantListProjection {
    Long getMerchantId();
    String getMerchantCode();
    String getMerchantName();
    String getBranchName();
    String getCategoryName();
    MerchantStatus getMerchantStatus();
    LocalDateTime getLastSuccessTransactionAt();
    Long getAssignedEmployeeId();
    Long getInactiveDays();
}
