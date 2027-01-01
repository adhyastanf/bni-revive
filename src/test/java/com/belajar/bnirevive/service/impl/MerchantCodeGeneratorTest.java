package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.repository.MerchantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantCodeGeneratorTest {

    @Mock
    private MerchantRepository merchantRepository;

    @InjectMocks
    private MerchantCodeGenerator generator;

    @Test
    void memformatNomorSequenceMenjadiEnamDigit() {
        when(merchantRepository.nextMerchantCodeSequence()).thenReturn(121L);

        assertEquals("MRC-000121", generator.next());
    }

    @Test
    void tetapBisaMenampungNomorLebihDariEnamDigit() {
        when(merchantRepository.nextMerchantCodeSequence()).thenReturn(1234567L);

        assertEquals("MRC-1234567", generator.next());
    }
}
