package com.belajar.bnirevive.service.interfaces;

import com.belajar.bnirevive.dto.projection.*;

import java.util.List;

public interface DashboardService {

    DashboardSummaryResponse getSummary(Long branchId);

    List<StatusDistributionResponse> getStatusDistribution(Long branchId);

    List<DormantByBranchResponse> getDormantByBranch(Long branchId);

    List<TrendResponse> getTrend(int months, Long branchId);

    JobStatusResponse getJobStatus();
}