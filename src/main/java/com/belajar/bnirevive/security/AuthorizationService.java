package com.belajar.bnirevive.security;

import com.belajar.bnirevive.entity.Merchant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AuthorizationService {

    public Long resolveBranchId(Long requestedBranchId) {
        UserPrincipal user = CurrentPrincipal.employee();
        if (user.isAdmin()) return requestedBranchId;
        if (user.branchId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akun tidak memiliki cabang");
        }
        return user.branchId();
    }

    public void assertCanAccessMerchant(Merchant merchant) {
        Object principal = CurrentPrincipal.principal();
        if (principal instanceof UserPrincipal user) {
            if (!user.isAdmin() && (user.branchId() == null || merchant.getBranch() == null
                    || !user.branchId().equals(merchant.getBranch().getId()))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Merchant berada di cabang lain");
            }
            return;
        }
        if (principal instanceof MerchantPrincipal merchantPrincipal
                && merchantPrincipal.merchantId().equals(merchant.getMerchantId())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akses merchant ditolak");
    }

    public void assertEmployeeCanAccessMerchant(Merchant merchant) {
        UserPrincipal user = CurrentPrincipal.employee();
        if (!user.isAdmin() && (user.branchId() == null || merchant.getBranch() == null
                || !user.branchId().equals(merchant.getBranch().getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Merchant berada di cabang lain");
        }
    }

    public void assertAdmin() {
        if (!CurrentPrincipal.employee().isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akses hanya untuk ADMIN");
        }
    }
}
