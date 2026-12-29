package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.merchant.MerchantRegistrationRequest;
import com.belajar.bnirevive.dto.merchant.MerchantRegistrationResponse;
import com.belajar.bnirevive.service.impl.MerchantRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/merchants")
@RequiredArgsConstructor
public class MerchantRegistrationController {
    private final MerchantRegistrationService registrationService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public MerchantRegistrationResponse register(@RequestBody @Valid MerchantRegistrationRequest request) {
        return registrationService.register(request);
    }
}
