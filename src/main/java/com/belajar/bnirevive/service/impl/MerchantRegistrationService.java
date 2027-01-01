package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.merchant.MerchantRegistrationRequest;
import com.belajar.bnirevive.dto.merchant.MerchantRegistrationResponse;
import com.belajar.bnirevive.entity.Branch;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.MerchantCategory;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.belajar.bnirevive.repository.BranchRepository;
import com.belajar.bnirevive.repository.MerchantCategoryRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Log4j2
public class MerchantRegistrationService {
    private final Clock clock;
    private final MerchantRepository merchantRepository;
    private final MerchantCodeGenerator merchantCodeGenerator;
    private final BranchRepository branchRepository;
    private final MerchantCategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public MerchantRegistrationResponse register(MerchantRegistrationRequest request) {
        String username = request.username().trim();
        if (merchantRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username sudah digunakan");
        }

        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Branch tidak ditemukan"));
        MerchantCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category tidak ditemukan"));

        String merchantCode = merchantCodeGenerator.next();

        Merchant merchant = new Merchant();
        merchant.setBranch(branch);
        merchant.setCategory(category);
        merchant.setMerchantCode(merchantCode);
        merchant.setMerchantName(request.merchantName().trim());
        merchant.setRegisteredAt(LocalDateTime.now(clock));
        merchant.setAddress(blankToNull(request.address()));
        merchant.setPhone(blankToNull(request.phone()));
        merchant.setMerchantStatus(MerchantStatus.NEVER_ACTIVE);
        merchant.setCurrentCycleNumber(0);
        merchant.setLastSuccessTransactionAt(null);
        merchant.setAssignedEmployee(null);
        merchant.setUsername(username);
        merchant.setPasswordHash(passwordEncoder.encode(request.password()));
        merchant.setIsActive(true);

        Merchant saved = merchantRepository.save(merchant);
        log.info("event=MERCHANT_REGISTERED merchant_id={} merchant_code={}",
                saved.getMerchantId(), saved.getMerchantCode());
        return MerchantRegistrationResponse.from(saved);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
