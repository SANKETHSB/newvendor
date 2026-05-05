package com.infosys.vms.controller;

import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.ProcurementDashboardDTO;
import com.infosys.vms.dto.response.VendorAnalyticsResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.service.AnalyticsService;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','COMPLIANCE_OFFICER')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final SecurityUtil securityUtil;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<ProcurementDashboardDTO>> dashboard() {
        User u = securityUtil.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getDashboard(u.getId())));
    }

    @GetMapping("/vendor/{vendorId}")
    public ResponseEntity<ApiResponse<VendorAnalyticsResponseDTO>> vendor(@PathVariable Long vendorId) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getVendorAnalytics(vendorId)));
    }

    @GetMapping("/spend")
    public ResponseEntity<ApiResponse<BigDecimal>> spend(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getSpendAnalytics(from, to)));
    }

    @GetMapping("/vendor-rankings")
    public ResponseEntity<ApiResponse<Page<VendorAnalyticsResponseDTO>>> rankings(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getVendorRankings(pageable)));
    }
}
