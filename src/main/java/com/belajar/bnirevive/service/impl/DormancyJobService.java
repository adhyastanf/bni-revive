package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.MerchantLastSuccessProjection;
import com.belajar.bnirevive.entity.*;
import com.belajar.bnirevive.repository.DormancyHistoryRepository;
import com.belajar.bnirevive.repository.JobLockRepository;
import com.belajar.bnirevive.repository.JobLogRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.utils.StatusCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
@Log4j2
public class DormancyJobService {

    private static final String JOB_NAME = "DAILY_DORMANCY_CHECK";
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    private final JobLogRepository jobLogRepository;
    private final JobLockRepository jobLockRepository;
    private final MerchantRepository merchantRepository;
    private final DormancyHistoryRepository dormancyHistoryRepository;
    private final StatusCalculator statusCalculator;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public JobLog start(TriggeredBy triggeredBy) {
        jobLockRepository.lockByJobLockName(JOB_NAME)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Job lock belum di-seed untuk " + JOB_NAME));

        LocalDateTime startedAt = now();
        JobLog jobLog = new JobLog();
        jobLog.setJobName(JOB_NAME);
        jobLog.setStartedAt(startedAt);
        jobLog.setExecutionStatus(JobExecutionStatus.RUNNING);
        jobLog.setTriggeredBy(triggeredBy);
        jobLog.setProcessedCount(0L);
        jobLog.setErrorCount(0L);
        return jobLogRepository.save(jobLog);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean checkMerchant(MerchantLastSuccessProjection m, JobLog jobLog) {
        StatusCalculator.StatusResult result =
                statusCalculator.calculate(m.getLastSuccessAt(), now());

        if (result.status().equals(m.getMerchantStatus())) {
            return false;
        }

        Merchant merchant = merchantRepository
                .findByIdForUpdate(m.getMerchantId())
                .orElse(null);
        if (merchant == null) return false;

        MerchantStatus previous = m.getMerchantStatus();

        merchant.setMerchantStatus(result.status());

        DormancyHistory history = new DormancyHistory();
        history.setMerchantId(merchant.getMerchantId());
        history.setEvaluatedAt(now());
        history.setLastTransactionAt(m.getLastSuccessAt());
        history.setInactiveDays(result.inactiveDays());
        history.setPreviousStatus(previous);
        history.setCurrentStatus(result.status());
        history.setDetectionSource("DAILY_CHECK");
        history.setJobLogId(jobLog.getId());
        history.setCycleNumber(merchant.getCurrentCycleNumber());

        dormancyHistoryRepository.save(history);

        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finish(JobLog jobLog, JobExecutionStatus status,
                       long processed, long errors, String errorMessage) {
        LocalDateTime finishedAt = now();
        jobLog.setExecutionStatus(status);
        jobLog.setFinishedAt(finishedAt);
        jobLog.setDurationMs(Duration.between(jobLog.getStartedAt(), finishedAt).toMillis());
        jobLog.setProcessedCount(processed);
        jobLog.setErrorCount(errors);
        if (errorMessage != null) jobLog.setErrorMessage(errorMessage);
        jobLogRepository.save(jobLog);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }


}
