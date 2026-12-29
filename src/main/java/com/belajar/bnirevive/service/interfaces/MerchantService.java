package com.belajar.bnirevive.service.interfaces;

import com.belajar.bnirevive.dto.projection.MerchantDetailResponse;
import com.belajar.bnirevive.dto.projection.MerchantListProjection;
import com.belajar.bnirevive.entity.MerchantStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MerchantService {

    Page<MerchantListProjection> getMerchants(
            MerchantStatus status,
            Long branchId,
            Long categoryId,
            String search,
            Pageable pageable);

    MerchantDetailResponse getMerchantDetail(Long merchantId);

}
