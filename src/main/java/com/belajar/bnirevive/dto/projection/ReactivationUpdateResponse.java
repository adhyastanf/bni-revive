package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.InactiveReason;
import com.belajar.bnirevive.entity.Reactivation;
import com.belajar.bnirevive.entity.ReactivationStatus;

import java.time.LocalDateTime;

public record ReactivationUpdateResponse(
        Long reactivationId,
        Long merchantId,
        Long employeeId,
        InactiveReason inactiveReason,
        String actionTaken,
        LocalDateTime followUpAt,
        ReactivationStatus status,
        LocalDateTime completedAt,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ReactivationUpdateResponse toDto(Reactivation r) {
        return new ReactivationUpdateResponse(
                r.getId(),
                r.getMerchant().getMerchantId(),
                r.getEmployee().getId(),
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