package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.projection.JobLogDetailResponse;
import com.belajar.bnirevive.entity.JobExecutionStatus;
import com.belajar.bnirevive.entity.JobLog;
import com.belajar.bnirevive.entity.TriggeredBy;
import com.belajar.bnirevive.service.interfaces.DormancyCheckerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobsController {

    private final DormancyCheckerService dormancyCheckerService;

    @PostMapping("/dormancy-check")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<JobLog> runManual() {
        JobLog jobLog = dormancyCheckerService.processDormantMerchant(TriggeredBy.MANUAL);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(jobLog);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<JobLog> list(
            @RequestParam(required = false) JobExecutionStatus executionStatus,
            @PageableDefault(size = 20) Pageable pageable) {
        return dormancyCheckerService.getJobLogs(executionStatus, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public JobLogDetailResponse detail(@PathVariable Long id) {
        return dormancyCheckerService.getJobLogDetail(id);
    }
}
