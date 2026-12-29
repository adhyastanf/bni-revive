package com.belajar.bnirevive.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentPrincipal {
    private CurrentPrincipal() {}

    public static UserPrincipal employee() {
        Object principal = principal();
        if (principal instanceof UserPrincipal user) return user;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Endpoint hanya untuk employee");
    }

    public static MerchantPrincipal merchant() {
        Object principal = principal();
        if (principal instanceof MerchantPrincipal merchant) return merchant;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Endpoint hanya untuk merchant");
    }

    public static Object principal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return authentication.getPrincipal();
    }
}
