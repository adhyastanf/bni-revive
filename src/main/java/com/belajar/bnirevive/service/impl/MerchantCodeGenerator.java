package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.repository.MerchantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MerchantCodeGenerator {
    private static final String FORMAT = "MRC-%06d";

    private final MerchantRepository merchantRepository;

    public String next() {
        return String.format(FORMAT, merchantRepository.nextMerchantCodeSequence());
    }
}
