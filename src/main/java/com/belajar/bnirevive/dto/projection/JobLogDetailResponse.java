package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.JobExecutionStatus;
import com.belajar.bnirevive.entity.JobLog;
import com.belajar.bnirevive.entity.TriggeredBy;

import java.time.LocalDateTime;

public record JobLogDetailResponse(
        Long jobLogId,
        String jobName,
        JobExecutionStatus executionStatus,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Long durationMs,
        Long processedCount,
        Long errorCount,
        String errorMessage,
        TriggeredBy triggeredBy,
        Long changeCount
) {
    public static JobLogDetailResponse toDto(JobLog j, Long changeCount) {
        return new JobLogDetailResponse(
                j.getId(),
                j.getJobName(),
                j.getExecutionStatus(),
                j.getStartedAt(),
                j.getFinishedAt(),
                j.getDurationMs(),
                j.getProcessedCount(),
                j.getErrorCount(),
                j.getErrorMessage(),
                j.getTriggeredBy(),
                changeCount
        );
    }
}
