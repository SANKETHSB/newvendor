package com.infosys.vms.scheduler;

import com.infosys.vms.service.ComplianceDocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DocumentExpiryScheduler {

    private final ComplianceDocumentService complianceDocumentService;

    @Scheduled(cron = "0 0 0 * * *")
    public void checkDocumentExpiry() {
        try {
            complianceDocumentService.checkAndFlagExpiredDocuments();
            log.info("Document expiry check complete");
        } catch (Exception ex) {
            log.error("Document expiry check failed", ex);
        }
    }
}
