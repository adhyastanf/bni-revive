package com.belajar.bnirevive.entity;

import jakarta.persistence.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "JOB_LOG")
public class JobLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "JOB_LOG_ID", nullable = false)
    private Long id;

    @Size(max = 100)
    @NotNull
    @Column(name = "JOB_NAME", nullable = false, length = 100)
    private String jobName;

    @NotNull
    @Column(name = "STARTED_AT", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "FINISHED_AT")
    private LocalDateTime finishedAt;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "EXECUTION_STATUS", nullable = false, length = 20)
    private JobExecutionStatus executionStatus;

    @Column(name = "PROCESSED_COUNT")
    private Long processedCount;

    @Column(name = "ERROR_COUNT")
    private Long errorCount;

    @Size(max = 1000)
    @Column(name = "ERROR_MESSAGE", length = 1000)
    private String errorMessage;

    @CreatedDate
    @NotNull
    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "DURATION_MS")
    private Long durationMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "TRIGGERED_BY", length = 20)
    private TriggeredBy triggeredBy;


}
