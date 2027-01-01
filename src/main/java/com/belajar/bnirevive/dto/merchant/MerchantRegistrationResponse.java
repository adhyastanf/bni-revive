package com.belajar.bnirevive.dto.merchant;

import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.MerchantStatus;

import java.time.LocalDateTime;

public record MerchantRegistrationResponse(
        Long merchantId,
        String merchantCode,
        String merchantName,
        Long branchId,
        Long categoryId,
        MerchantStatus merchantStatus,
        LocalDateTime registeredAt,
        String username
) {
    public static MerchantRegistrationResponse from(Merchant merchant) {
        return new MerchantRegistrationResponse(merchant.getMerchantId(), merchant.getMerchantCode(),
                merchant.getMerchantName(), merchant.getBranch().getId(), merchant.getCategory().getId(),
                merchant.getMerchantStatus(), merchant.getRegisteredAt(), merchant.getUsername());
    }
}
