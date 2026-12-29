package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.entity.QrisTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QrisTransactionRepository extends JpaRepository<QrisTransaction, Long> {

    org.springframework.data.domain.Page<QrisTransaction> findByMerchant_MerchantIdOrderByTransactionAtDesc(
            Long merchantId, org.springframework.data.domain.Pageable pageable);

    List<QrisTransaction> findTop10ByMerchantMerchantIdOrderByTransactionAtDesc(Long merchantId);

}