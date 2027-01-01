package com.belajar.bnirevive.service.impl;

import com.belajar.bnirevive.dto.projection.MerchantLastSuccessProjection;
import com.belajar.bnirevive.entity.DormancyHistory;
import com.belajar.bnirevive.entity.JobLog;
import com.belajar.bnirevive.entity.Merchant;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.belajar.bnirevive.repository.DormancyHistoryRepository;
import com.belajar.bnirevive.repository.JobLockRepository;
import com.belajar.bnirevive.repository.JobLogRepository;
import com.belajar.bnirevive.repository.MerchantRepository;
import com.belajar.bnirevive.utils.StatusCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DormancyJobServiceTest {

    @Mock
    private Clock clock;

    @Mock
    private JobLogRepository jobLogRepository;

    @Mock
    private JobLockRepository jobLockRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private DormancyHistoryRepository dormancyHistoryRepository;

    @Mock
    private StatusCalculator statusCalculator;

    @InjectMocks
    private DormancyJobService dormancyJobService;

    private JobLog jobLog;

    @BeforeEach
    void setUp() {
        jobLog = new JobLog();
        jobLog.setId(7L);
        org.mockito.Mockito.lenient().when(clock.instant()).thenReturn(Instant.parse("2026-01-12T03:00:00Z"));
        org.mockito.Mockito.lenient().when(clock.getZone()).thenReturn(ZoneId.of("Asia/Jakarta"));
    }

    @Test
    void br03StatusChangeDoesNotRecalculateLastSuccessTransactionAt() {
        LocalDateTime lastSuccess = LocalDateTime.of(2026, 1, 1, 12, 0);
        MerchantLastSuccessProjection projection = org.mockito.Mockito.mock(MerchantLastSuccessProjection.class);
        when(projection.getMerchantId()).thenReturn(1L);
        when(projection.getMerchantStatus()).thenReturn(MerchantStatus.DORMANT);
        when(projection.getLastSuccessAt()).thenReturn(lastSuccess);

        Merchant merchant = spy(new Merchant());
        merchant.setMerchantId(1L);
        merchant.setMerchantStatus(MerchantStatus.DORMANT);
        merchant.setLastSuccessTransactionAt(lastSuccess);
        merchant.setCurrentCycleNumber(0);
        org.mockito.Mockito.clearInvocations(merchant);
        when(merchantRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(merchant));
        when(statusCalculator.calculate(any(), any()))
                .thenReturn(new StatusCalculator.StatusResult(MerchantStatus.ACTIVE, 5L));

        assertTrue(dormancyJobService.checkMerchant(projection, jobLog));

        assertEquals(MerchantStatus.ACTIVE, merchant.getMerchantStatus());
        assertEquals(lastSuccess, merchant.getLastSuccessTransactionAt());
        verify(merchant, never()).setLastSuccessTransactionAt(any());

        ArgumentCaptor<DormancyHistory> historyCaptor = ArgumentCaptor.forClass(DormancyHistory.class);
        verify(dormancyHistoryRepository).save(historyCaptor.capture());
        DormancyHistory history = historyCaptor.getValue();
        assertEquals(1L, history.getMerchantId());
        assertEquals(lastSuccess, history.getLastTransactionAt());
        assertEquals(MerchantStatus.DORMANT, history.getPreviousStatus());
        assertEquals(MerchantStatus.ACTIVE, history.getCurrentStatus());
        assertEquals(7L, history.getJobLogId());
    }

    @Test
    void br03UnchangedStatusSkipsMerchantWithoutTouchingTimestamp() {
        LocalDateTime lastSuccess = LocalDateTime.of(2026, 1, 1, 12, 0);
        MerchantLastSuccessProjection projection = org.mockito.Mockito.mock(MerchantLastSuccessProjection.class);
        when(projection.getMerchantStatus()).thenReturn(MerchantStatus.ACTIVE);
        when(projection.getLastSuccessAt()).thenReturn(lastSuccess);
        when(statusCalculator.calculate(any(), any()))
                .thenReturn(new StatusCalculator.StatusResult(MerchantStatus.ACTIVE, 5L));

        assertFalse(dormancyJobService.checkMerchant(projection, jobLog));

        verifyNoInteractions(merchantRepository);
        verifyNoInteractions(dormancyHistoryRepository);
    }
}
