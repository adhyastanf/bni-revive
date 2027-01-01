package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.simulation.SimulateTransactionRequest;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.QrisTransaction;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.repository.QrisTransactionRepository;
import com.belajar.bnirevive.security.AuthorizationService;
import com.belajar.bnirevive.security.MerchantPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SimulationServiceTest {

    private static final Long MERCHANT_ID = 10L;
    private static final LocalDateTime EXISTING = LocalDateTime.of(2026, 1, 10, 10, 0);
    private static final LocalDateTime NEWER = LocalDateTime.of(2026, 1, 11, 10, 0);
    private static final LocalDateTime OLDER = LocalDateTime.of(2026, 1, 9, 10, 0);

    @Mock
    private Clock clock;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private QrisTransactionRepository transactionRepository;

    @Mock
    private AuthorizationService authorizationService;

    @InjectMocks
    private SimulationService simulationService;

    private Merchant merchant;

    @BeforeEach
    void setUp() {
        merchant = new Merchant();
        merchant.setMerchantId(MERCHANT_ID);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MerchantPrincipal(MERCHANT_ID, "merchant", "MRC-000001"), null, List.of()));
        org.mockito.Mockito.lenient()
                .when(clock.instant())
                .thenReturn(Instant.parse("2026-01-12T03:00:00Z"));
        org.mockito.Mockito.lenient()
                .when(clock.getZone())
                .thenReturn(ZoneId.of("Asia/Jakarta"));
        org.mockito.Mockito.lenient()
                .when(merchantRepository.findByIdForUpdate(MERCHANT_ID))
                .thenReturn(Optional.of(merchant));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void stubTransactionSave() {
        when(transactionRepository.save(any(QrisTransaction.class))).thenAnswer(invocation -> {
            QrisTransaction transaction = invocation.getArgument(0);
            transaction.setId(1L);
            return transaction;
        });
    }

    @Test
    void br10SuccessTransactionUpdatesLastSuccessTransactionAt() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(EXISTING);

        simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "SUCCESS", NEWER);

        assertEquals(NEWER, merchant.getLastSuccessTransactionAt());
        verify(merchantRepository).save(merchant);
    }

    @Test
    void br10FailedTransactionDoesNotUpdateLastSuccessTransactionAt() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(EXISTING);

        simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "FAILED", NEWER);

        assertEquals(EXISTING, merchant.getLastSuccessTransactionAt());
        verify(merchantRepository, never()).save(any());
    }

    @Test
    void br10OlderSuccessfulTransactionDoesNotOverrideNewerTimestamp() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(NEWER);

        simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "SUCCESS", OLDER);

        assertEquals(NEWER, merchant.getLastSuccessTransactionAt());
        verify(merchantRepository, never()).save(any());
    }

    @Test
    void br10DuplicateSuccessfulTimestampDoesNotRewriteTimestamp() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(EXISTING);

        simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "SUCCESS", EXISTING);

        assertEquals(EXISTING, merchant.getLastSuccessTransactionAt());
        verify(merchantRepository, never()).save(any());
    }

    @Test
    void br10MerchantWithoutSuccessTransactionKeepsNullTimestamp() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(null);

        simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "FAILED", NEWER);

        assertNull(merchant.getLastSuccessTransactionAt());
        verify(merchantRepository, never()).save(any());
    }

    @Test
    void br10MerchantWithoutSuccessTransactionGetsTimestampOnFirstSuccess() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(null);

        simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "SUCCESS", NEWER);

        assertEquals(NEWER, merchant.getLastSuccessTransactionAt());
        verify(merchantRepository).save(merchant);
    }

    @Test
    void br10MerchantUpdateFailurePropagatesSoTransactionRollsBack() {
        stubTransactionSave();
        merchant.setLastSuccessTransactionAt(EXISTING);
        when(merchantRepository.save(merchant)).thenThrow(new IllegalStateException("merchant update failed"));

        assertThrows(IllegalStateException.class,
                () -> simulationService.simulateForCurrentMerchant(BigDecimal.TEN, "SUCCESS", NEWER));

        verify(transactionRepository, times(1)).save(any(QrisTransaction.class));
        verify(merchantRepository, times(1)).save(merchant);
    }

    @Test
    void br10TransactionRecordingAndMerchantUpdateShareOneTransactionBoundary() throws Exception {
        Transactional simulate = SimulationService.class
                .getMethod("simulate", SimulateTransactionRequest.class)
                .getAnnotation(Transactional.class);
        Transactional portalSimulate = SimulationService.class
                .getMethod("simulateForCurrentMerchant", BigDecimal.class, String.class, LocalDateTime.class)
                .getAnnotation(Transactional.class);

        assertTrue(simulate != null);
        assertTrue(portalSimulate != null);
    }
}
