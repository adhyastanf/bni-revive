package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.entity.MerchantStatus;

import java.time.LocalDateTime;

public interface WatchlistRowProjection {
    Long getMerchantId();
    String getMerchantCode();
    String getMerchantName();
    String getBranchName();
    String getCategoryName();
    MerchantStatus getMerchantStatus();
    Integer getCurrentCycleNumber();
    Long getInactiveDays();
    Long getAssignedEmployeeId();
    String getAssignedEmployeeName();
    LocalDateTime getDormantSince();
    ReactivationStatus getFollowUpStatus();
    LocalDateTime getFollowUpAt();
    Long getReactivationId();
}
