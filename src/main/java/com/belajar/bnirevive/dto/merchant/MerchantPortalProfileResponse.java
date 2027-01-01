package com.belajar.bnirevive.dto.merchant;

import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.MerchantStatus;

import java.time.LocalDateTime;

public record MerchantPortalProfileResponse(
        Long merchantId,
        String merchantCode,
        String merchantName,
        String branchName,
        String categoryName,
        String address,
        String phone,
        MerchantStatus merchantStatus,
        LocalDateTime registeredAt
) {
    public static MerchantPortalProfileResponse from(Merchant merchant) {
        return new MerchantPortalProfileResponse(merchant.getMerchantId(), merchant.getMerchantCode(),
                merchant.getMerchantName(), merchant.getBranch().getBranchName(),
                merchant.getCategory().getCategoryName(), merchant.getAddress(), merchant.getPhone(),
                merchant.getMerchantStatus(), merchant.getRegisteredAt());
    }
}
