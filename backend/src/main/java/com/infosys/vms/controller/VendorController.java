package com.infosys.vms.controller;

import com.infosys.vms.dto.request.VendorApprovalDTO;
import com.infosys.vms.dto.request.VendorRegistrationRequestDTO;
import com.infosys.vms.dto.request.VendorUpdateRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.ApprovalHistoryEntryDTO;
import com.infosys.vms.dto.response.ApprovalTimeMetricsDTO;
import com.infosys.vms.dto.response.VendorResponseDTO;
import com.infosys.vms.dto.response.VendorSummaryDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.enums.VendorStatus;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.service.VendorService;
import com.infosys.vms.util.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vendors")
@RequiredArgsConstructor
public class VendorController {

    private final VendorService vendorService;
    private final SecurityUtil securityUtil;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<VendorResponseDTO>> register(@Valid @RequestBody VendorRegistrationRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(vendorService.registerVendor(dto), "Registration submitted. Please verify your email to complete registration."));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<Page<VendorResponseDTO>>> getAll(@RequestParam(required = false) VendorStatus status,
                                                                       Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getAllVendors(status, pageable)));
    }

    @GetMapping("/approved-summary")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<List<VendorSummaryDTO>>> getApprovedSummaries() {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getApprovedVendorSummaries()));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<Page<VendorResponseDTO>>> search(@RequestParam String keyword,
                                                                       Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.searchVendors(keyword, pageable)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('VENDOR')")
    public ResponseEntity<ApiResponse<VendorResponseDTO>> getMyVendor() {
        User user = securityUtil.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(vendorService.getMyVendor(user.getId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<VendorResponseDTO>> getById(@PathVariable Long id) {
        User actor = securityUtil.getCurrentUser();
        VendorResponseDTO vendor = vendorService.getVendorById(id);
        if (actor.getRole() == UserRole.VENDOR && !vendor.getUserId().equals(actor.getId())) {
            throw new UnauthorizedAccessException("Cannot access another vendor's profile");
        }
        return ResponseEntity.ok(ApiResponse.success(vendor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<VendorResponseDTO>> update(@PathVariable Long id,
                                                                 @Valid @RequestBody VendorUpdateRequestDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.updateVendorProfile(id, dto), "Vendor updated"));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VendorResponseDTO>> approve(@PathVariable Long id,
                                                                  @Valid @RequestBody VendorApprovalDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.approveVendor(id, dto), "Vendor approved"));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VendorResponseDTO>> reject(@PathVariable Long id,
                                                                 @Valid @RequestBody VendorApprovalDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.rejectVendor(id, dto), "Vendor rejected"));
    }

    /** US-03 AC #7: full approval history for a vendor, sourced from the immutable audit log. */
    @GetMapping("/{id}/approval-history")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','COMPLIANCE_OFFICER')")
    public ResponseEntity<ApiResponse<List<ApprovalHistoryEntryDTO>>> approvalHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getApprovalHistory(id)));
    }

    /** US-03 AC #10: aggregate approval-time metrics (registration → approval latency). */
    @GetMapping("/metrics/approval-time")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<ApprovalTimeMetricsDTO>> approvalTimeMetrics() {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getApprovalTimeMetrics()));
    }
}
