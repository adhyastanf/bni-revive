package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.merchant.MerchantRegistrationOptionsResponse;
import com.belajar.bnirevive.repository.BranchRepository;
import com.belajar.bnirevive.repository.MerchantCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MerchantRegistrationOptionsService {
    private final BranchRepository branchRepository;
    private final MerchantCategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public MerchantRegistrationOptionsResponse getOptions() {
        List<MerchantRegistrationOptionsResponse.BranchOption> branches = branchRepository.findAllByOrderByBranchNameAsc().stream()
                .map(branch -> new MerchantRegistrationOptionsResponse.BranchOption(
                        branch.getId(), branch.getBranchCode(), branch.getBranchName(), branch.getCity()))
                .toList();
        List<MerchantRegistrationOptionsResponse.CategoryOption> categories = categoryRepository.findAllByOrderByCategoryNameAsc().stream()
                .map(category -> new MerchantRegistrationOptionsResponse.CategoryOption(
                        category.getId(), category.getCategoryCode(), category.getCategoryName()))
                .toList();
        return new MerchantRegistrationOptionsResponse(branches, categories);
    }
}
