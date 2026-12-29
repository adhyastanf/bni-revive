package com.belajar.bnirevive.dto.auth;

public record CurrentUserResponse(
        String accountType,
        Long employeeId,
        Long merchantId,
        String username,
        String role,
        Long branchId,
        String merchantCode
) {
}
