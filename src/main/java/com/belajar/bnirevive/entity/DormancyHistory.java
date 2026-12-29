package com.belajar.bnirevive.entity;

import jakarta.persistence.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "DORMANCY_HISTORY")
public class DormancyHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DORMANCY_HISTORY_ID", nullable = false)
    private Long dormancyHistoryId;

    @Column(name = "MERCHANT_ID", nullable = false)
    private Long merchantId;

    @Column(name = "JOB_LOG_ID")
    private Long jobLogId;

    @NotNull
    @Column(name = "EVALUATED_AT", nullable = false)
    private LocalDateTime evaluatedAt;

    @Column(name = "LAST_TRANSACTION_AT")
    private LocalDateTime lastTransactionAt;

    @Column(name = "INACTIVE_DAYS")
    private Long inactiveDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "PREVIOUS_STATUS", length = 20)
    private MerchantStatus previousStatus;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "CURRENT_STATUS", nullable = false, length = 20)
    private MerchantStatus currentStatus;

    @Size(max = 30)
    @Column(name = "DETECTION_SOURCE", length = 30)
    private String detectionSource;

    @CreatedDate
    @NotNull
    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "CYCLE_NUMBER", nullable = false)
    private Integer cycleNumber;


}
