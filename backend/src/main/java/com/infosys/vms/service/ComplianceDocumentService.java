package com.infosys.vms.service;

import com.infosys.vms.dto.request.ComplianceDocumentMetadataDTO;
import com.infosys.vms.dto.response.ComplianceDocumentResponseDTO;
import com.infosys.vms.dto.response.ComplianceSummaryDTO;
import com.infosys.vms.entity.ComplianceDocument;
import com.infosys.vms.entity.User;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.ComplianceStatus;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.enums.VendorStatus;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.ComplianceDocumentRepository;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.util.FileStorageUtil;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComplianceDocumentService {

    private final ComplianceDocumentRepository complianceDocumentRepository;
    private final VendorRepository vendorRepository;
    private final FileStorageUtil fileStorageUtil;
    private final ModelMapper modelMapper;
    private final SecurityUtil securityUtil;
    private final AuditLogService auditLogService;

    @Value("${compliance.document.expiry-warning-days:30}")
    private int expiryWarningDays;

    @Transactional
    public ComplianceDocumentResponseDTO uploadDocument(Long vendorId, MultipartFile file,
                                                        ComplianceDocumentMetadataDTO metadata) {
        User actor = securityUtil.getCurrentUser();
        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", vendorId));
        if (actor.getRole() == UserRole.VENDOR && !vendor.getUser().getId().equals(actor.getId())) {
            throw new UnauthorizedAccessException("Cannot upload documents for another vendor");
        }

        // US-03 AC #11: once a vendor is APPROVED, their existing compliance documents are locked.
        // Re-uploading a document with the same name would effectively edit the approved record.
        // New document names are still allowed so vendors can add renewals for different doc types.
        if (vendor.getStatus() == VendorStatus.APPROVED) {
            boolean sameNameExists = complianceDocumentRepository.findByVendorId(vendorId).stream()
                    .anyMatch(d -> d.getDocumentName().equalsIgnoreCase(metadata.getDocumentName()));
            if (sameNameExists) {
                throw new BusinessRuleViolationException(
                        "This document already exists for an approved vendor and cannot be edited. "
                                + "Contact an administrator to revise approved compliance documents.");
            }
        }

        String storedPath = fileStorageUtil.storeFile(file, "vendor-" + vendorId);

        ComplianceDocument doc = ComplianceDocument.builder()
                .vendor(vendor)
                .documentName(metadata.getDocumentName())
                .filePath(storedPath)
                .fileType(file.getContentType())
                .fileSize(file.getSize())
                .issueDate(metadata.getIssueDate())
                .expiryDate(metadata.getExpiryDate())
                .version(1)
                .complianceStatus(computeStatus(metadata.getExpiryDate()))
                .build();
        doc = complianceDocumentRepository.save(doc);

        auditLogService.log(actor, AuditAction.CREATE, "ComplianceDocument", doc.getId(),
                null, doc.getDocumentName(), null);

        return modelMapper.map(doc, ComplianceDocumentResponseDTO.class);
    }

    public List<ComplianceDocumentResponseDTO> getDocumentsByVendor(Long vendorId) {
        return complianceDocumentRepository.findByVendorId(vendorId).stream()
                .map(d -> modelMapper.map(d, ComplianceDocumentResponseDTO.class))
                .collect(Collectors.toList());
    }

    public ComplianceDocument getDocumentEntity(Long id) {
        return complianceDocumentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ComplianceDocument", "id", id));
    }

    public ComplianceSummaryDTO getComplianceSummary() {
        long total = vendorRepository.count();
        long compliant = vendorRepository.findAll().stream()
                .filter(v -> Boolean.TRUE.equals(v.getIsCompliant()))
                .count();
        long nonCompliant = total - compliant;
        List<ComplianceDocument> all = complianceDocumentRepository.findAll();
        long expiring = all.stream().filter(d -> d.getComplianceStatus() == ComplianceStatus.EXPIRING_SOON).count();
        long expired = all.stream().filter(d -> d.getComplianceStatus() == ComplianceStatus.EXPIRED).count();
        long valid = all.stream().filter(d -> d.getComplianceStatus() == ComplianceStatus.VALID).count();
        return ComplianceSummaryDTO.builder()
                .totalVendors(total)
                .compliantVendors(compliant)
                .nonCompliantVendors(nonCompliant)
                .expiringSoonDocs(expiring)
                .expiredDocs(expired)
                .validDocs(valid)
                .build();
    }

    @Transactional
    public void checkAndFlagExpiredDocuments() {
        LocalDate today = LocalDate.now();
        LocalDate warnUntil = today.plusDays(expiryWarningDays);
        List<ComplianceDocument> all = complianceDocumentRepository.findAll();
        for (ComplianceDocument doc : all) {
            ComplianceStatus oldStatus = doc.getComplianceStatus();
            ComplianceStatus newStatus = computeStatus(doc.getExpiryDate());
            if (oldStatus != newStatus) {
                doc.setComplianceStatus(newStatus);
                complianceDocumentRepository.save(doc);
                if (newStatus == ComplianceStatus.EXPIRED) {
                    Vendor vendor = doc.getVendor();
                    vendor.setIsCompliant(false);
                    vendor.setStatus(VendorStatus.NON_COMPLIANT);
                    vendorRepository.save(vendor);
                }
            }
            // unused warnUntil silences for now; could send warnings here
        }
    }

    private ComplianceStatus computeStatus(LocalDate expiryDate) {
        if (expiryDate == null) return ComplianceStatus.VALID;
        LocalDate today = LocalDate.now();
        if (expiryDate.isBefore(today)) return ComplianceStatus.EXPIRED;
        if (expiryDate.isBefore(today.plusDays(expiryWarningDays))) return ComplianceStatus.EXPIRING_SOON;
        return ComplianceStatus.VALID;
    }
}
