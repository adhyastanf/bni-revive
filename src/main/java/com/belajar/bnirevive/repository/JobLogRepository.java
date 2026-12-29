package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.entity.JobExecutionStatus;
import com.belajar.bnirevive.entity.JobLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobLogRepository extends JpaRepository<JobLog, Long> {
    Page<JobLog> findAllByOrderByStartedAtDesc(Pageable pageable);

    Page<JobLog> findByExecutionStatus(JobExecutionStatus status, Pageable pageable);

    boolean existsByJobNameAndExecutionStatus(String jobName, JobExecutionStatus status);

    Optional<JobLog> findTopByOrderByStartedAtDesc();
}
