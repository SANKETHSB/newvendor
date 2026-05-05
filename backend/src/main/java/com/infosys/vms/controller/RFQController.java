package com.infosys.vms.controller;

import com.infosys.vms.dto.request.RFQCreateRequestDTO;
import com.infosys.vms.dto.request.RFQUpdateRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.RFQResponseDTO;
import com.infosys.vms.dto.response.RFQRevisionResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.RFQStatus;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.service.RFQService;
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
@RequestMapping("/api/rfqs")
@RequiredArgsConstructor
public class RFQController {

    private final RFQService rfqService;
    private final VendorService vendorService;
    private final SecurityUtil securityUtil;
    private final VendorRepository vendorRepository;

    @PostMapping
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<RFQResponseDTO>> create(@Valid @RequestBody RFQCreateRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(rfqService.createRFQ(dto), "RFQ created"));
    }

    @PostMapping("/{id}/attachment")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<String>> uploadAttachment(@PathVariable Long id,
                                                                @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        String path = rfqService.uploadAttachment(id, file);
        return ResponseEntity.ok(ApiResponse.success(path, "Attachment uploaded"));
    }

    @GetMapping("/{id}/attachment")
    public ResponseEntity<org.springframework.core.io.Resource> downloadAttachment(@PathVariable Long id) {
        var result = rfqService.downloadAttachment(id);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + result.getFilename() + "\"")
                .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM)
                .body(result.getResource());
    }

    @GetMapping("/check-duplicate")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<List<RFQResponseDTO>>> checkDuplicate(@RequestParam String title) {
        List<RFQResponseDTO> similar = rfqService.findSimilarRFQs(title);
        return ResponseEntity.ok(ApiResponse.success(similar));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PROCUREMENT_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<Page<RFQResponseDTO>>> getAll(@RequestParam(required = false) RFQStatus status,
                                                                    Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.getAllRFQs(status, pageable)));
    }

    @GetMapping("/my-assigned")
    @PreAuthorize("hasRole('VENDOR')")
    public ResponseEntity<ApiResponse<Page<RFQResponseDTO>>> getMyAssigned(Pageable pageable) {
        User actor = securityUtil.getCurrentUser();
        Vendor vendor = vendorRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile found"));
        vendorService.ensureApproved(vendor); // US-02 AC #11
        return ResponseEntity.ok(ApiResponse.success(rfqService.getMyAssignedRFQs(vendor.getId(), pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RFQResponseDTO>> getById(@PathVariable Long id) {
        User actor = securityUtil.getCurrentUser();
        RFQResponseDTO rfq = rfqService.getRFQById(id);
        if (actor.getRole() == UserRole.VENDOR) {
            Vendor v = vendorRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile"));
            vendorService.ensureApproved(v); // US-02 AC #11
            boolean invited = rfq.getInvitedVendors() != null && rfq.getInvitedVendors().stream()
                    .anyMatch(iv -> iv.getId().equals(v.getId()));
            if (!invited) throw new UnauthorizedAccessException("Not invited to this RFQ");
        }
        return ResponseEntity.ok(ApiResponse.success(rfq));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
    public ResponseEntity<ApiResponse<RFQResponseDTO>> update(@PathVariable Long id,
                                                              @Valid @RequestBody RFQUpdateRequestDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.updateRFQ(id, dto), "RFQ updated"));
    }

    @GetMapping("/{id}/revisions")
    @PreAuthorize("hasAnyRole('PROCUREMENT_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<RFQRevisionResponseDTO>>> revisions(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.getRevisions(id)));
    }

    @GetMapping("/{id}/snapshots")
    @PreAuthorize("hasAnyRole('PROCUREMENT_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<com.infosys.vms.entity.RFQSnapshot>>> snapshots(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.getRFQSnapshots(id)));
    }

    @GetMapping("/{id}/snapshots/{revisionNumber}")
    @PreAuthorize("hasAnyRole('PROCUREMENT_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<com.infosys.vms.entity.RFQSnapshot>> snapshotByRevision(
            @PathVariable Long id, @PathVariable Integer revisionNumber) {
        return ResponseEntity.ok(ApiResponse.success(rfqService.getRFQSnapshotByRevision(id, revisionNumber)));
    }
}
