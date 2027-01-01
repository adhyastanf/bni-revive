package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.dto.projection.DormantByBranchProjection;
import com.belajar.bnirevive.dto.projection.MerchantLastSuccessProjection;
import com.belajar.bnirevive.dto.projection.MerchantListProjection;
import com.belajar.bnirevive.dto.projection.StatusCountProjection;
import com.belajar.bnirevive.entity.Merchant;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {

    Optional<Merchant> findByUsername(String username);

    boolean existsByUsername(String username);

    @Query(value = "SELECT SEQ_MERCHANT_CODE.NEXTVAL FROM DUAL", nativeQuery = true)
    Long nextMerchantCodeSequence();

    @Query(
            value = """
        SELECT m.merchant_id          AS merchantId,
               m.merchant_code        AS merchantCode,
               m.merchant_name        AS merchantName,
               b.branch_name          AS branchName,
               c.category_name        AS categoryName,
               m.merchant_status      AS merchantStatus,
               m.last_success_transaction_at AS lastSuccessTransactionAt,
               m.assigned_employee_id AS assignedEmployeeId,
               CASE
                   WHEN m.last_success_transaction_at IS NULL THEN NULL
                   ELSE TRUNC(SYSDATE) - TRUNC(m.last_success_transaction_at)
               END AS inactiveDays
        FROM MERCHANT m
        LEFT JOIN BRANCH b ON b.branch_id = m.branch_id
        LEFT JOIN MERCHANT_CATEGORY c ON c.category_id = m.category_id
        WHERE (:status IS NULL OR m.merchant_status = :status)
          AND (:branchId IS NULL OR m.branch_id = :branchId)
          AND (:categoryId IS NULL OR m.category_id = :categoryId)
          AND (:search IS NULL OR LOWER(m.merchant_name) LIKE LOWER('%' || :search || '%')
                                OR LOWER(m.merchant_code) LIKE LOWER('%' || :search || '%'))
        ORDER BY
            CASE m.merchant_status
                WHEN 'DORMANT' THEN 1
                WHEN 'INACTIVE' THEN 2
                WHEN 'AT_RISK' THEN 3
                WHEN 'ACTIVE' THEN 4
                WHEN 'NEVER_ACTIVE' THEN 5
                ELSE 6
            END,
            m.last_success_transaction_at ASC NULLS LAST
        """,
            countQuery = """
        SELECT COUNT(*)
        FROM MERCHANT m
        LEFT JOIN BRANCH b ON b.branch_id = m.branch_id
        LEFT JOIN MERCHANT_CATEGORY c ON c.category_id = m.category_id
        WHERE (:status IS NULL OR m.merchant_status = :status)
          AND (:branchId IS NULL OR m.branch_id = :branchId)
          AND (:categoryId IS NULL OR m.category_id = :categoryId)
          AND (:search IS NULL OR LOWER(m.merchant_name) LIKE LOWER('%' || :search || '%')
                                OR LOWER(m.merchant_code) LIKE LOWER('%' || :search || '%'))
        """,
            nativeQuery = true
    )
    Page<MerchantListProjection> findListMerchant(
            @Param("status") String status,
            @Param("branchId") Long branchId,
            @Param("categoryId") Long categoryId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query(value = """
    SELECT m.merchant_id          AS merchantId,
           m.merchant_code        AS merchantCode,
           m.merchant_name        AS merchantName,
           b.branch_name          AS branchName,
           c.category_name        AS categoryName,
           m.merchant_status      AS merchantStatus,
           m.last_success_transaction_at AS lastSuccessTransactionAt,
           m.assigned_employee_id AS assignedEmployeeId,
           CASE
               WHEN m.last_success_transaction_at IS NULL THEN NULL
               ELSE TRUNC(SYSDATE) - TRUNC(m.last_success_transaction_at)
           END AS inactiveDays
    FROM MERCHANT m
    LEFT JOIN BRANCH b ON b.branch_id = m.branch_id
    LEFT JOIN MERCHANT_CATEGORY c ON c.category_id = m.category_id
    WHERE m.merchant_id = :merchantId
    """, nativeQuery = true)
    Optional<MerchantListProjection> findMerchantInfo(@Param("merchantId") Long merchantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query("SELECT m FROM Merchant m WHERE m.merchantId = :id")
    Optional<Merchant> findByIdForUpdate(@Param("id") Long id);

    @Query("""
    SELECT m.merchantId AS merchantId,
           m.merchantName AS merchantName,
           m.merchantStatus AS merchantStatus,
           m.lastSuccessTransactionAt AS lastSuccessAt
    FROM Merchant m
""")
    List<MerchantLastSuccessProjection> findAllWithLastSuccess();

    @Query("""
    SELECT m.merchantStatus AS status, COUNT(m) AS count
    FROM Merchant m
    WHERE (:branchId IS NULL OR m.branch.id = :branchId)
    GROUP BY m.merchantStatus
""")
    List<StatusCountProjection> countByStatus(@Param("branchId") Long branchId);

    @Query("""
    SELECT COUNT(m) FROM Merchant m
    WHERE (:branchId IS NULL OR m.branch.id = :branchId)
""")
    Long countMerchant(@Param("branchId") Long branchId);

    @Query("""
    SELECT b.id AS branchId, b.branchName AS branchName,
           COUNT(m) AS dormantCount
    FROM Merchant m
    JOIN m.branch b
    WHERE m.merchantStatus = MerchantStatus.DORMANT
      AND (:branchId IS NULL OR m.branch.id = :branchId)
    GROUP BY b.id, b.branchName
    ORDER BY COUNT(m) DESC
""")
    List<DormantByBranchProjection> countDormantByBranch(@Param("branchId") Long branchId);
}
