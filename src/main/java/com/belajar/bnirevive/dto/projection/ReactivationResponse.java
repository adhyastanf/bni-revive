package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.Reactivation;
import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.entity.InactiveReason;

import java.time.LocalDateTime;

public record ReactivationResponse(
        Long reactivationId,
        Long merchantId,
        String merchantName,          // opsional, kalau mau
        Long employeeId,
        String employeeName,          // opsional
        InactiveReason inactiveReason,
        String actionTaken,
        LocalDateTime followUpAt,
        ReactivationStatus status,
        LocalDateTime completedAt,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ReactivationResponse toDto(Reactivation r) {
        return new ReactivationResponse(
                r.getId(),
                r.getMerchant() != null ? r.getMerchant().getMerchantId() : null,
                r.getMerchant() != null ? r.getMerchant().getMerchantName() : null,
                r.getEmployee() != null ? r.getEmployee().getId() : null,
                r.getEmployee() != null ? r.getEmployee().getEmployeeName() : null,
                r.getInactiveReason(),
                r.getActionTaken(),
                r.getFollowUpAt(),
                r.getStatus(),
                r.getCompletedAt(),
                r.getNotes(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}
