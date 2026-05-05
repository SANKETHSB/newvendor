package com.infosys.vms.controller;

import com.infosys.vms.dto.request.ComplianceDocumentMetadataDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.ComplianceDocumentResponseDTO;
import com.infosys.vms.dto.response.ComplianceSummaryDTO;
import com.infosys.vms.entity.ComplianceDocument;
import com.infosys.vms.entity.User;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.service.ComplianceDocumentService;
import com.infosys.vms.util.FileStorageUtil;
import com.infosys.vms.util.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class ComplianceDocumentController {

    private final ComplianceDocumentService complianceDocumentService;
    private final FileStorageUtil fileStorageUtil;
    private final SecurityUtil securityUtil;

    @PostMapping("/api/vendors/{vendorId}/documents")
    @PreAuthorize("hasAnyRole('VENDOR','ADMIN')")
    public ResponseEntity<ApiResponse<ComplianceDocumentResponseDTO>> upload(
            @PathVariable Long vendorId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentName") String documentName,
            @RequestParam("issueDate") String issueDate,
            @RequestParam("expiryDate") String expiryDate) {
        ComplianceDocumentMetadataDTO meta = ComplianceDocumentMetadataDTO.builder()
                .documentName(documentName)
                .issueDate(LocalDate.parse(issueDate))
                .expiryDate(LocalDate.parse(expiryDate))
                .build();
        return ResponseEntity.ok(ApiResponse.success(
                complianceDocumentService.uploadDocument(vendorId, file, meta),
                "Document uploaded"));
    }

    @GetMapping("/api/vendors/{vendorId}/documents")
    public ResponseEntity<ApiResponse<List<ComplianceDocumentResponseDTO>>> getByVendor(@PathVariable Long vendorId) {
        return ResponseEntity.ok(ApiResponse.success(complianceDocumentService.getDocumentsByVendor(vendorId)));
    }

    @GetMapping("/api/vendors/{vendorId}/documents/{docId}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long vendorId, @PathVariable Long docId) {
        User actor = securityUtil.getCurrentUser();
        ComplianceDocument doc = complianceDocumentService.getDocumentEntity(docId);
        if (actor.getRole() == UserRole.VENDOR && !doc.getVendor().getUser().getId().equals(actor.getId())) {
            throw new UnauthorizedAccessException("Cannot download other vendor's documents");
        }
        byte[] data = fileStorageUtil.readFile(doc.getFilePath());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getDocumentName() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new ByteArrayResource(data));
    }

    @GetMapping("/api/compliance/summary")
    @PreAuthorize("hasAnyRole('ADMIN','COMPLIANCE_OFFICER')")
    public ResponseEntity<ApiResponse<ComplianceSummaryDTO>> summary() {
        return ResponseEntity.ok(ApiResponse.success(complianceDocumentService.getComplianceSummary()));
    }
}
