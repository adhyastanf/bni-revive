package com.belajar.bnirevive.scheduler;

import com.belajar.bnirevive.entity.TriggeredBy;
import com.belajar.bnirevive.service.interfaces.DormancyCheckerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Log4j2
public class DailyDormancyScheduler {

    private final DormancyCheckerService dormancyCheckerService;

    @Scheduled(
            cron = "${app.job.schedule.cron:0 0 0 * * *}",
            zone = "${app.job.schedule.timezone:Asia/Jakarta}"
    )
    public void runDaily() {
        try {
            dormancyCheckerService.processDormantMerchant(TriggeredBy.SCHEDULER);
        } catch (Exception e) {
            log.error("event=DORMANCY_SCHEDULER_ERROR", e);
        }
    }
}