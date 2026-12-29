package com.belajar.bnirevive.dto.merchant;

import java.util.List;

public record MerchantRegistrationOptionsResponse(
        List<BranchOption> branches,
        List<CategoryOption> categories
) {
    public record BranchOption(Long id, String code, String name, String city) {}
    public record CategoryOption(Long id, String code, String name) {}
}
