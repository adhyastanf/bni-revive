package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.projection.*;
import com.belajar.bnirevive.service.interfaces.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public DashboardSummaryResponse summary(
            @RequestParam(required = false) Long branchId) {
        return dashboardService.getSummary(branchId);
    }

    @GetMapping("/status-distribution")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public List<StatusDistributionResponse> statusDistribution(
            @RequestParam(required = false) Long branchId) {
        return dashboardService.getStatusDistribution(branchId);
    }

    @GetMapping("/dormant-by-branch")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public List<DormantByBranchResponse> dormantByBranch(
            @RequestParam(required = false) Long branchId) {
        return dashboardService.getDormantByBranch(branchId);
    }

    @GetMapping("/trend")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public List<TrendResponse> trend(
            @RequestParam(defaultValue = "6") int months,
            @RequestParam(required = false) Long branchId) {
        return dashboardService.getTrend(months, branchId);
    }

    @GetMapping("/job-status")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','SUPERVISOR')")
    public JobStatusResponse jobStatus() {
        return dashboardService.getJobStatus();
    }
}
