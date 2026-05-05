package com.infosys.vms.scheduler;

import com.infosys.vms.service.RFQService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RFQClosureScheduler {

    private final RFQService rfqService;

    @Scheduled(cron = "0 * * * * *")
    public void closeExpiredRFQs() {
        try {
            int closed = rfqService.closeExpiredRFQs();
            if (closed > 0) log.info("Auto-closed {} expired RFQs", closed);
        } catch (Exception ex) {
            log.error("RFQ auto-closure failed", ex);
        }
    }
}
