package com.belajar.bnirevive.repository;

import com.belajar.bnirevive.entity.MerchantCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MerchantCategoryRepository extends JpaRepository<MerchantCategory, Long> {
    List<MerchantCategory> findAllByOrderByCategoryNameAsc();
}
