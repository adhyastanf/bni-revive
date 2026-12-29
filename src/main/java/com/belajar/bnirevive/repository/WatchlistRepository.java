package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.dto.projection.ReactivationStatusCountProjection;
import com.belajar.bnirevive.dto.projection.WatchlistRowProjection;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.ReactivationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WatchlistRepository extends JpaRepository<Merchant, Long> {

    @Query(value = """
        SELECT m.merchant_id            AS merchantId,
               m.merchant_code          AS merchantCode,
               m.merchant_name          AS merchantName,
               b.branch_name            AS branchName,
               c.category_name          AS categoryName,
               m.merchant_status        AS merchantStatus,
               m.current_cycle_number   AS currentCycleNumber,
               COALESCE(dh.inactive_days,
                        TRUNC(SYSDATE) - TRUNC(m.last_success_transaction_at)) AS inactiveDays,
               m.assigned_employee_id   AS assignedEmployeeId,
               e.employee_name          AS assignedEmployeeName,
               dh.evaluated_at          AS dormantSince,
               COALESCE(r.status, 'PENDING') AS followUpStatus,
               r.follow_up_at           AS followUpAt,
               r.reactivation_id        AS reactivationId
        FROM merchant m
        JOIN branch b            ON b.branch_id = m.branch_id
        JOIN merchant_category c ON c.category_id = m.category_id
        LEFT JOIN employee e     ON e.employee_id = m.assigned_employee_id
        LEFT JOIN dormancy_history dh
               ON dh.merchant_id = m.merchant_id
              AND dh.current_status = 'DORMANT'
              AND dh.cycle_number = m.current_cycle_number
              AND dh.evaluated_at = (
                  SELECT MAX(dh2.evaluated_at)
                  FROM dormancy_history dh2
                  WHERE dh2.merchant_id = m.merchant_id
                    AND dh2.current_status = 'DORMANT'
                    AND dh2.cycle_number = m.current_cycle_number
              )
        LEFT JOIN reactivation r
               ON r.merchant_id = m.merchant_id
              AND r.cycle_number = m.current_cycle_number
              AND r.reactivation_id = (
                  SELECT MAX(r2.reactivation_id)
                  FROM reactivation r2
                  WHERE r2.merchant_id = m.merchant_id
                    AND r2.cycle_number = m.current_cycle_number
              )
        WHERE m.merchant_status = 'DORMANT'
          AND (:branchId IS NULL OR m.branch_id = :branchId)
          AND (:followUpStatus IS NULL
               OR COALESCE(r.status, 'PENDING') = :followUpStatus)
          AND (:search IS NULL
               OR LOWER(m.merchant_name) LIKE '%' || LOWER(:search) || '%'
               OR LOWER(m.merchant_code) LIKE '%' || LOWER(:search) || '%')
            ORDER BY COALESCE(dh.inactive_days,
                          TRUNC(SYSDATE) - TRUNC(m.last_success_transaction_at)) DESC NULLS LAST
        """,
            countQuery = """
        SELECT COUNT(*)
        FROM merchant m
        LEFT JOIN dormancy_history dh
               ON dh.merchant_id = m.merchant_id
              AND dh.current_status = 'DORMANT'
              AND dh.cycle_number = m.current_cycle_number
              AND dh.evaluated_at = (
                  SELECT MAX(dh2.evaluated_at)
                  FROM dormancy_history dh2
                  WHERE dh2.merchant_id = m.merchant_id
                    AND dh2.current_status = 'DORMANT'
                    AND dh2.cycle_number = m.current_cycle_number
              )
        LEFT JOIN reactivation r
               ON r.merchant_id = m.merchant_id
              AND r.cycle_number = m.current_cycle_number
              AND r.reactivation_id = (
                  SELECT MAX(r2.reactivation_id)
                  FROM reactivation r2
                  WHERE r2.merchant_id = m.merchant_id
                    AND r2.cycle_number = m.current_cycle_number
              )
        WHERE m.merchant_status = 'DORMANT'
          AND (:branchId IS NULL OR m.branch_id = :branchId)
          AND (:followUpStatus IS NULL
               OR COALESCE(r.status, 'PENDING') = :followUpStatus)
          AND (:search IS NULL
               OR LOWER(m.merchant_name) LIKE '%' || LOWER(:search) || '%'
               OR LOWER(m.merchant_code) LIKE '%' || LOWER(:search) || '%')
        """,
            nativeQuery = true)
    Page<WatchlistRowProjection> findWatchlist(
            @Param("branchId") Long branchId,
            @Param("followUpStatus") String followUpStatus,
            @Param("search") String search,
            Pageable pageable
    );

    @Query(value = """
        SELECT COALESCE(r.status, 'PENDING') AS status,
               COUNT(*) AS count
        FROM merchant m
        LEFT JOIN reactivation r
               ON r.merchant_id = m.merchant_id
              AND r.cycle_number = m.current_cycle_number
              AND r.reactivation_id = (
                  SELECT MAX(r2.reactivation_id)
                  FROM reactivation r2
                  WHERE r2.merchant_id = m.merchant_id
                    AND r2.cycle_number = m.current_cycle_number
              )
        WHERE m.merchant_status = 'DORMANT'
          AND (:branchId IS NULL OR m.branch_id = :branchId)
        GROUP BY COALESCE(r.status, 'PENDING')
        """,
            nativeQuery = true)
    List<ReactivationStatusCountProjection> summarizeByFollowUpStatus(@Param("branchId") Long branchId);
}
