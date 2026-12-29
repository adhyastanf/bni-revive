package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.InactiveReason;
import com.belajar.bnirevive.entity.ReactivationStatus;

import java.time.LocalDateTime;

public interface ReactivationHistoryProjection {
    Long getReactivationId();
    Long getMerchantId();
    String getMerchantCode();
    String getMerchantName();
    Long getBranchId();
    String getBranchName();
    Long getEmployeeId();
    String getEmployeeName();
    InactiveReason getInactiveReason();
    String getActionTaken();
    LocalDateTime getFollowUpAt();
    ReactivationStatus getStatus();
    LocalDateTime getCompletedAt();
    String getNotes();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
}
