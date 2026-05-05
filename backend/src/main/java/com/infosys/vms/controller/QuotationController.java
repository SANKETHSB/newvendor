package com.infosys.vms.controller;

import com.infosys.vms.dto.request.QuotationSubmitRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.QuotationResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.service.QuotationService;
import com.infosys.vms.util.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quotations")
@RequiredArgsConstructor
public class QuotationController {

    private final QuotationService quotationService;
    private final SecurityUtil securityUtil;
    private final VendorRepository vendorRepository;

    @PostMapping
    @PreAuthorize("hasRole('VENDOR')")
    public ResponseEntity<ApiResponse<QuotationResponseDTO>> submit(@Valid @RequestBody QuotationSubmitRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(quotationService.submitQuotation(dto), "Quotation submitted"));
    }

    @GetMapping("/rfq/{rfqId}")
    @PreAuthorize("hasAnyRole('PROCUREMENT_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<QuotationResponseDTO>>> getByRFQ(@PathVariable Long rfqId) {
        return ResponseEntity.ok(ApiResponse.success(quotationService.getQuotationsByRFQ(rfqId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<QuotationResponseDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(quotationService.getQuotationById(id)));
    }

    @GetMapping("/my-quotations")
    @PreAuthorize("hasRole('VENDOR')")
    public ResponseEntity<ApiResponse<List<QuotationResponseDTO>>> getMine() {
        User actor = securityUtil.getCurrentUser();
        Vendor v = vendorRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile"));
        return ResponseEntity.ok(ApiResponse.success(quotationService.getMyQuotations(v.getId())));
    }

    @PostMapping("/{id}/document")
    @PreAuthorize("hasRole('VENDOR')")
    public ResponseEntity<ApiResponse<String>> uploadDocument(@PathVariable Long id,
                                                              @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        String path = quotationService.uploadSupportingDocument(id, file);
        return ResponseEntity.ok(ApiResponse.success(path, "Supporting document uploaded"));
    }

    @GetMapping("/{id}/document")
    public ResponseEntity<org.springframework.core.io.Resource> downloadDocument(@PathVariable Long id) {
        var result = quotationService.downloadSupportingDocument(id);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + result.getFilename() + "\"")
                .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM)
                .body(result.getResource());
    }
}
