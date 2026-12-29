package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.DormancyHistory;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.QrisTransaction;
import com.belajar.bnirevive.entity.Reactivation;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.entity.InactiveReason;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MerchantDetailResponse(
        MerchantListProjection merchant,
        List<TransactionDto> transactions,
        List<DormancyHistoryDto> dormancyHistories,
        ReactivationDto lastReactivation
) {
    public static MerchantDetailResponse toDto(
            Merchant merchant,
            MerchantListProjection info,
            List<QrisTransaction> transactions,
            List<DormancyHistory> dormancyHistories,
            Reactivation lastReactivation) {
        return new MerchantDetailResponse(
                info,
                transactions.stream().map(TransactionDto::from).toList(),
                dormancyHistories.stream().map(DormancyHistoryDto::from).toList(),
                lastReactivation != null ? ReactivationDto.from(lastReactivation) : null
        );
    }

    public record TransactionDto(
            Long transactionId,
            LocalDateTime transactionAt,
            String transactionStatus,
            BigDecimal amount
    ) {
        public static TransactionDto from(QrisTransaction t) {
            return new TransactionDto(
                    t.getId(),
                    t.getTransactionAt(),
                    t.getTransactionStatus(),
                    t.getTransactionAmount()
            );
        }
    }

    public record DormancyHistoryDto(
            Long dormancyHistoryId,
            java.time.LocalDateTime evaluatedAt,
            Long inactiveDays,
            MerchantStatus previousStatus,
            MerchantStatus currentStatus,
            String detectionSource
    ) {
        public static DormancyHistoryDto from(DormancyHistory h) {
            return new DormancyHistoryDto(
                    h.getDormancyHistoryId(),
                    h.getEvaluatedAt(),
                    h.getInactiveDays(),
                    h.getPreviousStatus(),
                    h.getCurrentStatus(),
                    h.getDetectionSource()
            );
        }
    }

    public record ReactivationDto(
            Long reactivationId,
            ReactivationStatus status,
            InactiveReason inactiveReason,
            String actionTaken,
            java.time.LocalDateTime followUpAt,
            java.time.LocalDateTime completedAt,
            String notes,
            Long employeeId,
            java.time.LocalDateTime createdAt
    ) {
        public static ReactivationDto from(Reactivation r) {
            return new ReactivationDto(
                    r.getId(),
                    r.getStatus(),
                    r.getInactiveReason(),
                    r.getActionTaken(),
                    r.getFollowUpAt(),
                    r.getCompletedAt(),
                    r.getNotes(),
                    r.getEmployee().getId(),
                    r.getCreatedAt()
            );
        }
    }
}
