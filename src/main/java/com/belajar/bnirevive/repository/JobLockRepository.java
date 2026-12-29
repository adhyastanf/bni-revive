package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.entity.JobLock;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface JobLockRepository extends JpaRepository<JobLock, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "0"))
    @Query("SELECT j FROM JobLock j WHERE j.jobName = :jobName")
    Optional<JobLock> lockByJobLockName(@Param("jobName") String jobName);

}
