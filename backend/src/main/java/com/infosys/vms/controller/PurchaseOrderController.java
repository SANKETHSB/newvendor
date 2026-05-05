package com.infosys.vms.controller;

import com.infosys.vms.dto.request.POCreateRequestDTO;
import com.infosys.vms.dto.request.POStatusUpdateDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.PurchaseOrderResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.POStatus;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.service.PurchaseOrderService;
import com.infosys.vms.util.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;
    private final SecurityUtil securityUtil;
    private final VendorRepository vendorRepository;

    @PostMapping
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<PurchaseOrderResponseDTO>> create(@Valid @RequestBody POCreateRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(purchaseOrderService.generatePO(dto), "Purchase Order generated"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PROCUREMENT_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<Page<PurchaseOrderResponseDTO>>> getAll(
            @RequestParam(required = false) POStatus status, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(purchaseOrderService.getAllPOs(status, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PurchaseOrderResponseDTO>> getById(@PathVariable Long id) {
        User actor = securityUtil.getCurrentUser();
        PurchaseOrderResponseDTO po = purchaseOrderService.getPOById(id);
        if (actor.getRole() == UserRole.VENDOR) {
            Vendor v = vendorRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile"));
            if (!po.getVendorId().equals(v.getId())) {
                throw new UnauthorizedAccessException("Cannot view another vendor's PO");
            }
        }
        return ResponseEntity.ok(ApiResponse.success(po));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<PurchaseOrderResponseDTO>> updateStatus(@PathVariable Long id,
                                                                              @Valid @RequestBody POStatusUpdateDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(purchaseOrderService.updateStatus(id, dto), "Status updated"));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long id) {
        User actor = securityUtil.getCurrentUser();
        PurchaseOrderResponseDTO po = purchaseOrderService.getPOById(id);
        if (actor.getRole() == UserRole.VENDOR) {
            Vendor v = vendorRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile"));
            if (!po.getVendorId().equals(v.getId())) {
                throw new UnauthorizedAccessException("Cannot download another vendor's PO");
            }
        }
        byte[] pdf = purchaseOrderService.downloadPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + po.getPoNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(new ByteArrayResource(pdf));
    }

    @GetMapping("/vendor/{vendorId}")
    public ResponseEntity<ApiResponse<List<PurchaseOrderResponseDTO>>> byVendor(@PathVariable Long vendorId) {
        User actor = securityUtil.getCurrentUser();
        if (actor.getRole() == UserRole.VENDOR) {
            Vendor v = vendorRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile"));
            if (!v.getId().equals(vendorId)) {
                throw new UnauthorizedAccessException("Cannot view another vendor's POs");
            }
        }
        return ResponseEntity.ok(ApiResponse.success(purchaseOrderService.getPOsByVendor(vendorId)));
    }
}
