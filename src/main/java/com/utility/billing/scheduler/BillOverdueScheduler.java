package com.utility.billing.scheduler;

import com.utility.billing.service.BillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that marks overdue postpaid bills via the database cursor procedure.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BillOverdueScheduler {

    private final BillService billService;

    @Scheduled(cron = "${billing.overdue-cron:0 0 1 * * *}")
    public void processOverdueBills() {
        log.info("Scheduled overdue bill processing started");
        billService.processOverdueBills();
        log.info("Scheduled overdue bill processing completed");
    }
}
