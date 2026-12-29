package com.belajar.bnirevive.utils;

import com.belajar.bnirevive.entity.MerchantStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
public class StatusCalculator {

    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    private static final long AT_RISK_MIN_DAYS   = 30;
    private static final long INACTIVE_MIN_DAYS  = 60;
    private static final long DORMANT_MIN_DAYS   = 90;

    public StatusResult calculate(LocalDateTime lastSuccessAt, LocalDateTime now) {
        // BR-02: tidak ada transaksi SUCCESS sama sekali
        if (lastSuccessAt == null) {
            return new StatusResult(MerchantStatus.NEVER_ACTIVE, 0L);
        }

        LocalDate today = now.atZone(ZONE).toLocalDate();
        LocalDate lastDate = lastSuccessAt.atZone(ZONE).toLocalDate();

        // BR-02: transaksi di masa depan di-clamp ke 0 hari
        long inactiveDays = ChronoUnit.DAYS.between(lastDate, today);
        if (inactiveDays < 0) {
            inactiveDays = 0;
        }

        MerchantStatus status;
        if (inactiveDays >= DORMANT_MIN_DAYS) {
            status = MerchantStatus.DORMANT;
        } else if (inactiveDays >= INACTIVE_MIN_DAYS) {
            status = MerchantStatus.INACTIVE;
        } else if (inactiveDays >= AT_RISK_MIN_DAYS) {
            status = MerchantStatus.AT_RISK;
        } else {
            status = MerchantStatus.ACTIVE;
        }

        return new StatusResult(status, inactiveDays);
    }

    public record StatusResult(MerchantStatus status, Long inactiveDays) {}
}
