package com.belajar.bnirevive.service.interfaces;

import com.belajar.bnirevive.dto.projection.*;
import com.belajar.bnirevive.entity.ReactivationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReactivationService {

    Page<MerchantReactivationProjection> getHistoryReactivationMerchant(Long merchantId, Pageable pageable);

    Page<ReactivationHistoryProjection> getReactivation(ReactivationStatus status, Long branchId, Pageable pageable);

    ReactivationResponse getById(Long reactivationId);

    ReactivationResponse updateStatusFollowUp(Long reactivationId, ReactivationUpdateRequest request);

    ReactivationResponse submitReactivation(ReactivationCreateRequest request);
}
