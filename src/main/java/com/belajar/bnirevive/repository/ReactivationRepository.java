package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.dto.projection.MerchantReactivationProjection;
import com.belajar.bnirevive.dto.projection.ReactivationCountProjection;
import com.belajar.bnirevive.dto.projection.ReactivationHistoryProjection;
import com.belajar.bnirevive.entity.Reactivation;
import com.belajar.bnirevive.entity.ReactivationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReactivationRepository extends JpaRepository<Reactivation, Long> {

    @Query(value = """
    SELECT
        r.REACTIVATION_ID AS reactivationId,
        e.EMPLOYEE_NAME   AS employeeName,
        r.INACTIVE_REASON AS inactiveReason,
        r.ACTION_TAKEN    AS actionTaken,
        r.FOLLOW_UP_AT    AS followUpAt,
        r.STATUS          AS status,
        r.COMPLETED_AT    AS completedAt,
        r.NOTES           AS notes,
        r.CREATED_AT      AS createdAt,
        r.UPDATED_AT      AS updatedAt
    FROM REACTIVATION r
    LEFT JOIN EMPLOYEE e ON e.EMPLOYEE_ID = r.EMPLOYEE_ID
    WHERE r.MERCHANT_ID = :merchantId
    ORDER BY r.CREATED_AT DESC, r.REACTIVATION_ID DESC
    """,
            countQuery = """
    SELECT COUNT(*)
    FROM REACTIVATION r
    WHERE r.MERCHANT_ID = :merchantId
    """,
            nativeQuery = true)
    Page<MerchantReactivationProjection> findByMerchantId(
            @Param("merchantId") Long merchantId,
            Pageable pageable
    );

    @Query(
            value = """
        SELECT
            r.REACTIVATION_ID AS reactivationId,
            m.MERCHANT_ID     AS merchantId,
            m.MERCHANT_CODE   AS merchantCode,
            m.MERCHANT_NAME   AS merchantName,
            b.BRANCH_ID       AS branchId,
            b.BRANCH_NAME     AS branchName,
            e.EMPLOYEE_ID     AS employeeId,
            e.EMPLOYEE_NAME   AS employeeName,
            r.INACTIVE_REASON AS inactiveReason,
            r.ACTION_TAKEN    AS actionTaken,
            r.FOLLOW_UP_AT    AS followUpAt,
            r.STATUS          AS status,
            r.COMPLETED_AT    AS completedAt,
            r.NOTES           AS notes,
            r.CREATED_AT      AS createdAt,
            r.UPDATED_AT      AS updatedAt
        FROM REACTIVATION r
        JOIN MERCHANT m ON m.MERCHANT_ID = r.MERCHANT_ID
        JOIN BRANCH   b ON b.BRANCH_ID   = m.BRANCH_ID
        LEFT JOIN EMPLOYEE e ON e.EMPLOYEE_ID = r.EMPLOYEE_ID
        WHERE (:status   IS NULL OR r.STATUS    = :status)
          AND (:branchId IS NULL OR m.BRANCH_ID = :branchId)
        ORDER BY r.CREATED_AT DESC, r.REACTIVATION_ID DESC
    """,
            countQuery = """
        SELECT COUNT(*)
        FROM REACTIVATION r
        JOIN MERCHANT m ON m.MERCHANT_ID = r.MERCHANT_ID
        WHERE (:status   IS NULL OR r.STATUS    = :status)
          AND (:branchId IS NULL OR m.BRANCH_ID = :branchId)
    """,
            nativeQuery = true)
    Page<ReactivationHistoryProjection> getHistoryReactivation(
            @Param("status") String status,
            @Param("branchId") Long branchId,
            Pageable pageable
    );

    boolean existsByMerchant_MerchantIdAndStatusIn(Long merchantId, List<ReactivationStatus> status);

    Optional<Reactivation> findTopByMerchantMerchantIdOrderByCreatedAtDesc(Long merchantId);

    @Query("""
    SELECT COUNT(r) FROM Reactivation r
    WHERE r.status IN (
        ReactivationStatus.COMPLETED,
        ReactivationStatus.FAILED
    )
    AND (:branchId IS NULL OR r.merchant.branch.id = :branchId)
""")
    Long countCompletedAndFailed(@Param("branchId") Long branchId);

    @Query("""
    SELECT COUNT(r) FROM Reactivation r
    WHERE r.status = ReactivationStatus.COMPLETED
    AND (:branchId IS NULL OR r.merchant.branch.id = :branchId)
""")
    Long countCompleted(@Param("branchId") Long branchId);

    @Query("""
    SELECT COUNT(r) FROM Reactivation r
    WHERE (:branchId IS NULL OR r.merchant.branch.id = :branchId)
""")
    Long countTotalReactivation(@Param("branchId") Long branchId);

    @Query("""
    SELECT COUNT(r) FROM Reactivation r
    WHERE r.status = ReactivationStatus.CANCELLED
    AND (:branchId IS NULL OR r.merchant.branch.id = :branchId)
""")
    Long countCancelled(@Param("branchId") Long branchId);

    @Query(value = """
    SELECT TO_CHAR(r.completed_at, 'YYYY-MM') AS month, COUNT(*) AS count
    FROM REACTIVATION r
    JOIN MERCHANT m ON m.merchant_id = r.merchant_id
    WHERE r.status = 'COMPLETED'
      AND r.completed_at >= ADD_MONTHS(TRUNC(SYSDATE, 'MM'), -:months)
      AND (:branchId IS NULL OR m.branch_id = :branchId)
    GROUP BY TO_CHAR(r.completed_at, 'YYYY-MM')
    ORDER BY TO_CHAR(r.completed_at, 'YYYY-MM')
    """, nativeQuery = true)
    List<ReactivationCountProjection> countReactivatedTrend(@Param("months") int months,
                                                            @Param("branchId") Long branchId);
}
