package com.belajar.bnirevive.security;

public record UserPrincipal(Long employeeId, String username, String role, Long branchId) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
