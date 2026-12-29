package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.dto.projection.TrendProjection;
import com.belajar.bnirevive.entity.DormancyHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DormancyHistoryRepository extends JpaRepository<DormancyHistory, Long> {

    List<DormancyHistory> findByMerchantIdOrderByEvaluatedAtDesc(Long merchantId);

    Long countByJobLogId(Long jobLogId);

    @Query(value = """
        SELECT TO_CHAR(d.evaluated_at, 'YYYY-MM') AS month, COUNT(*) AS count
        FROM DORMANCY_HISTORY d
        JOIN MERCHANT m ON m.merchant_id = d.merchant_id
        WHERE d.current_status = 'DORMANT'
          AND d.evaluated_at >= ADD_MONTHS(TRUNC(SYSDATE, 'MM'), -:months)
          AND (:branchId IS NULL OR m.branch_id = :branchId)
        GROUP BY TO_CHAR(d.evaluated_at, 'YYYY-MM')
        ORDER BY TO_CHAR(d.evaluated_at, 'YYYY-MM')
        """, nativeQuery = true)
    List<TrendProjection> countDormantTrend(@Param("months") int months,
                                            @Param("branchId") Long branchId);
}
