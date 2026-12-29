package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.JobLogDetailResponse;
import com.belajar.bnirevive.dto.projection.MerchantLastSuccessProjection;
import com.belajar.bnirevive.entity.JobExecutionStatus;
import com.belajar.bnirevive.entity.JobLog;
import com.belajar.bnirevive.entity.TriggeredBy;
import com.belajar.bnirevive.repository.DormancyHistoryRepository;
import com.belajar.bnirevive.repository.JobLogRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.service.interfaces.DormancyCheckerService;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Log4j2
public class DormancyCheckerServiceImpl implements DormancyCheckerService {

    private static final String JOB_NAME = "DAILY_DORMANCY_CHECK";

    private final JobLogRepository jobLogRepository;
    private final MerchantRepository merchantRepository;
    private final DormancyHistoryRepository dormancyHistoryRepository;
    private final DormancyJobService jobTx;

    @Override
    public JobLog processDormantMerchant(TriggeredBy triggeredBy) {
        if (jobLogRepository.existsByJobNameAndExecutionStatus(
                JOB_NAME, JobExecutionStatus.RUNNING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Dormancy check sedang berjalan");
        }

        JobLog jobLog;
        try {
            jobLog = jobTx.start(triggeredBy);
        } catch (LockTimeoutException | PessimisticLockException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Dormancy check sedang berjalan (lock timeout)");
        }

        long processed = 0;
        long errors = 0;

        try {
            List<MerchantLastSuccessProjection> merchants =
                    merchantRepository.findAllWithLastSuccess();

            for (MerchantLastSuccessProjection m : merchants) {
                try {
                    if (jobTx.checkMerchant(m, jobLog)) {
                        processed++;
                    }
                } catch (LockTimeoutException | PessimisticLockException e) {
                    errors++;
                    log.warn("event=DORMANCY_LOCK_TIMEOUT merchant_id={}",
                            m.getMerchantId());
                } catch (Exception e) {
                    errors++;
                    log.error("event=DORMANCY_MERCHANT_ERROR merchant_id={}",
                            m.getMerchantId(), e);
                }
            }

            jobTx.finish(jobLog, JobExecutionStatus.SUCCESS,
                    processed, errors, null);

        } catch (Exception e) {
            jobTx.finish(jobLog, JobExecutionStatus.FAILED,
                    processed, errors, e.getMessage());
            log.error("event=DORMANCY_JOB_FAILED job_log_id={}", jobLog.getId(), e);
        }

        return jobLog;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobLog> getJobLogs(JobExecutionStatus executionStatus, Pageable pageable) {
        if (executionStatus != null) {
            return jobLogRepository.findByExecutionStatus(executionStatus, pageable);
        }
        return jobLogRepository.findAllByOrderByStartedAtDesc(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public JobLogDetailResponse getJobLogDetail(Long jobLogId) {
        JobLog jobLog = jobLogRepository.findById(jobLogId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Job log tidak ditemukan"));

        long changeCount = dormancyHistoryRepository.countByJobLogId(jobLogId);

        return JobLogDetailResponse.toDto(jobLog, changeCount);
    }
}
