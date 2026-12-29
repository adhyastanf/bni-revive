package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.merchant.MerchantRegistrationOptionsResponse;
import com.belajar.bnirevive.service.impl.MerchantRegistrationOptionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/public/merchant-registration-options")
public class MerchantRegistrationOptionsController {
    private final MerchantRegistrationOptionsService optionsService;

    @GetMapping
    public MerchantRegistrationOptionsResponse getOptions() {
        return optionsService.getOptions();
    }
}
