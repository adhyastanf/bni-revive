package com.belajar.bnirevive.security;

import java.time.LocalDateTime;

public record AuthTokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        LocalDateTime expiresAt,
        LocalDateTime refreshTokenExpiresAt,
        String accountType,
        Long employeeId,
        Long merchantId,
        String username,
        String role,
        Long branchId,
        String merchantCode
) {
    public static AuthTokenResponse employee(JwtService.IssuedToken access, JwtService.IssuedToken refresh,
                                             LocalDateTime accessExpiresAt, LocalDateTime refreshExpiresAt,
                                             UserPrincipal user) {
        return new AuthTokenResponse(access.value(), refresh.value(), "Bearer", accessExpiresAt,
                refreshExpiresAt, "EMPLOYEE",
                user.employeeId(), null, user.username(), user.role(), user.branchId(), null);
    }

    public static AuthTokenResponse merchant(JwtService.IssuedToken access, JwtService.IssuedToken refresh,
                                             LocalDateTime accessExpiresAt, LocalDateTime refreshExpiresAt,
                                             MerchantPrincipal merchant) {
        return new AuthTokenResponse(access.value(), refresh.value(), "Bearer", accessExpiresAt,
                refreshExpiresAt, "MERCHANT",
                null, merchant.merchantId(), merchant.username(), "MERCHANT", null, merchant.merchantCode());
    }
}
