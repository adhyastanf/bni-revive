package com.belajar.bnirevive.service.interfaces;

import com.belajar.bnirevive.dto.projection.JobLogDetailResponse;
import com.belajar.bnirevive.entity.JobExecutionStatus;
import com.belajar.bnirevive.entity.JobLog;
import com.belajar.bnirevive.entity.TriggeredBy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DormancyCheckerService {

    JobLog processDormantMerchant(TriggeredBy triggeredBy);

    Page<JobLog> getJobLogs(JobExecutionStatus executionStatus, Pageable pageable);
    JobLogDetailResponse getJobLogDetail(Long jobLogId);
}
