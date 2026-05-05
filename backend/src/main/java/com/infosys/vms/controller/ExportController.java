package com.infosys.vms.controller;

import com.infosys.vms.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/exports")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @GetMapping("/vendors")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<byte[]> vendors(@RequestParam(defaultValue = "csv") String format) {
        if ("excel".equalsIgnoreCase(format)) {
            byte[] data = exportService.exportVendorsToExcel();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"vendors.xlsx\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(data);
        }
        byte[] data = exportService.exportVendorsToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"vendors.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(data);
    }

    @GetMapping("/rfqs/{rfqId}/comparison")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<byte[]> rfqComparison(@PathVariable Long rfqId) {
        byte[] data = exportService.exportRFQComparisonToPdf(rfqId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rfq-" + rfqId + "-comparison.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<byte[]> purchaseOrders() {
        byte[] data = exportService.exportPOHistoryToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"purchase-orders.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(data);
    }

    @GetMapping("/rfqs/{rfqId}/revisions")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<byte[]> rfqRevisions(@PathVariable Long rfqId) {
        byte[] data = exportService.exportRFQRevisionsToPdf(rfqId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rfq-" + rfqId + "-revisions.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }
}
