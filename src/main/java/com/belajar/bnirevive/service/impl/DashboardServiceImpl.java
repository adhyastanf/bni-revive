package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.*;
import com.belajar.bnirevive.entity.JobLog;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.belajar.bnirevive.repository.DormancyHistoryRepository;
import com.belajar.bnirevive.repository.JobLogRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.repository.ReactivationRepository;
import com.belajar.bnirevive.service.interfaces.DashboardService;
import com.belajar.bnirevive.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Log4j2
public class DashboardServiceImpl implements DashboardService {

    private final MerchantRepository merchantRepository;
    private final ReactivationRepository reactivationRepository;
    private final DormancyHistoryRepository dormancyHistoryRepository;
    private final JobLogRepository jobLogRepository;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(Long branchId) {

        branchId = authorizationService.resolveBranchId(branchId);

        long total = merchantRepository.countMerchant(branchId);

        // count per status
        Map<MerchantStatus, Long> statusCount = merchantRepository
                .countByStatus(branchId).stream()
                .collect(Collectors.toMap(
                        StatusCountProjection::getStatus,
                        StatusCountProjection::getCount,
                        Long::sum
                ));

        long active = statusCount.getOrDefault(MerchantStatus.ACTIVE, 0L);
        long atRisk = statusCount.getOrDefault(MerchantStatus.AT_RISK, 0L);
        long inactive = statusCount.getOrDefault(MerchantStatus.INACTIVE, 0L);
        long dormant = statusCount.getOrDefault(MerchantStatus.DORMANT, 0L);
        long neverActive = statusCount.getOrDefault(MerchantStatus.NEVER_ACTIVE, 0L);

        // KPI
        BigDecimal dormancyRate = rate(dormant, total);

        long completed = reactivationRepository.countCompleted(branchId);
        long completedAndFailed = reactivationRepository.countCompletedAndFailed(branchId);
        BigDecimal reactivationSuccessRate = rate(completed, completedAndFailed);

        long totalReactivation = reactivationRepository.countTotalReactivation(branchId);
        long cancelled = reactivationRepository.countCancelled(branchId);
        long totalNonCancelled = totalReactivation - cancelled;
        BigDecimal followUpCompletionRate = rate(completedAndFailed, totalNonCancelled);
        BigDecimal cancellationRate = rate(cancelled, totalReactivation);

        return new DashboardSummaryResponse(
                total, active, atRisk, inactive, dormant, neverActive,
                dormancyRate, reactivationSuccessRate,
                followUpCompletionRate, cancellationRate
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<StatusDistributionResponse> getStatusDistribution(Long branchId) {
        branchId = authorizationService.resolveBranchId(branchId);
        return merchantRepository.countByStatus(branchId).stream()
                .map(p -> new StatusDistributionResponse(
                        p.getStatus(), p.getCount()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DormantByBranchResponse> getDormantByBranch(Long branchId) {
        branchId = authorizationService.resolveBranchId(branchId);
        return merchantRepository.countDormantByBranch(branchId).stream()
                .map(p -> new DormantByBranchResponse(
                        p.getBranchId(), p.getBranchName(), p.getDormantCount()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrendResponse> getTrend(int months, Long branchId) {

        branchId = authorizationService.resolveBranchId(branchId);

        // dormant per bulan
        Map<String, Long> dormantMap = dormancyHistoryRepository
                .countDormantTrend(months, branchId).stream()
                .collect(Collectors.toMap(
                        TrendProjection::getMonth,
                        TrendProjection::getCount,
                        Long::sum
                ));

        // reactivated per bulan
        Map<String, Long> reactivatedMap = reactivationRepository
                .countReactivatedTrend(months, branchId).stream()
                .collect(Collectors.toMap(
                        ReactivationCountProjection::getMonth,
                        ReactivationCountProjection::getCount,
                        Long::sum
                ));

        // gabung semua bulan (union key)
        Set<String> allMonths = new TreeSet<>();
        allMonths.addAll(dormantMap.keySet());
        allMonths.addAll(reactivatedMap.keySet());

        return allMonths.stream()
                .map(m -> new TrendResponse(
                        m,
                        dormantMap.getOrDefault(m, 0L),
                        reactivatedMap.getOrDefault(m, 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JobStatusResponse getJobStatus() {
        JobLog jobLog = jobLogRepository.findTopByOrderByStartedAtDesc()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Belum ada job log"));

        return new JobStatusResponse(
                jobLog.getId(),
                jobLog.getJobName(),
                jobLog.getExecutionStatus(),
                jobLog.getStartedAt(),
                jobLog.getFinishedAt(),
                jobLog.getDurationMs(),
                jobLog.getProcessedCount(),
                jobLog.getErrorCount(),
                jobLog.getTriggeredBy()
        );
    }

    private BigDecimal rate(long numerator, long denominator) {
        if (denominator == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(numerator)
                .divide(BigDecimal.valueOf(denominator), 4, RoundingMode.HALF_UP);
    }
}
