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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantRegistrationServiceTest {

    @Mock
    private Clock clock;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private MerchantCodeGenerator merchantCodeGenerator;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private MerchantCategoryRepository categoryRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private MerchantRegistrationService registrationService;

    @BeforeEach
    void setUp() {
        lenient().when(clock.instant()).thenReturn(Instant.parse("2027-01-02T02:00:00Z"));
        lenient().when(clock.getZone()).thenReturn(ZoneId.of("Asia/Jakarta"));
    }

    private MerchantRegistrationRequest request() {
        return new MerchantRegistrationRequest("Warung Maju", 1L, 2L, null, null, "warungmaju", "rahasia123");
    }

    private void stubValidReferences() {
        Branch branch = new Branch();
        branch.setId(1L);
        MerchantCategory category = new MerchantCategory();
        category.setId(2L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(passwordEncoder.encode("rahasia123")).thenReturn("hash");
        when(merchantRepository.save(any(Merchant.class))).thenAnswer(invocation -> {
            Merchant merchant = invocation.getArgument(0);
            merchant.setMerchantId(99L);
            return merchant;
        });
    }

    @Test
    void selaluMemakaiKodeDariGenerator() {
        when(merchantRepository.existsByUsername("warungmaju")).thenReturn(false);
        when(merchantCodeGenerator.next()).thenReturn("MRC-000121");
        stubValidReferences();

        MerchantRegistrationResponse response = registrationService.register(request());

        assertEquals("MRC-000121", response.merchantCode());
        assertEquals(MerchantStatus.NEVER_ACTIVE, response.merchantStatus());
        assertEquals(99L, response.merchantId());
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), response.registeredAt());
    }

    @Test
    void menolakUsernameDuplikatSebelumGenerateKode() {
        when(merchantRepository.existsByUsername("warungmaju")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> registrationService.register(request()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(merchantCodeGenerator, never()).next();
        verify(merchantRepository, never()).save(any());
    }
}
