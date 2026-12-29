package com.belajar.bnirevive.dto.merchant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MerchantRegistrationRequest(
        @NotBlank @Size(max = 100) String merchantName,
        @Size(max = 30) String merchantCode,
        @NotNull Long branchId,
        @NotNull Long categoryId,
        @Size(max = 255) String address,
        @Size(max = 20) String phone,
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(min = 8, max = 100) String password
) {
}
