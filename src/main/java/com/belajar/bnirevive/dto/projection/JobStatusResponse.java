package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.JobExecutionStatus;
import com.belajar.bnirevive.entity.TriggeredBy;

import java.time.LocalDateTime;

public record JobStatusResponse(
        Long jobLogId,
        String jobName,
        JobExecutionStatus executionStatus,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Long durationMs,
        Long processedCount,
        Long errorCount,
        TriggeredBy triggeredBy
) {}
