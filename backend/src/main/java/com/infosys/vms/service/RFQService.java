package com.infosys.vms.service;

import com.infosys.vms.dto.request.RFQCreateRequestDTO;
import com.infosys.vms.dto.request.RFQLineItemDTO;
import com.infosys.vms.dto.request.RFQUpdateRequestDTO;
import com.infosys.vms.dto.response.RFQLineItemResponseDTO;
import com.infosys.vms.dto.response.RFQResponseDTO;
import com.infosys.vms.dto.response.RFQRevisionResponseDTO;
import com.infosys.vms.dto.response.VendorSummaryDTO;
import com.infosys.vms.entity.*;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.NotificationType;
import com.infosys.vms.enums.RFQStatus;
import com.infosys.vms.enums.VendorStatus;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.*;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RFQService {

    private final RFQRepository rfqRepository;
    private final VendorRepository vendorRepository;
    private final RFQRevisionHistoryRepository revisionHistoryRepository;
    private final RFQAwardRepository rfqAwardRepository;
    private final SecurityUtil securityUtil;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final FileStorageService fileStorageService;
    private final RFQSnapshotRepository rfqSnapshotRepository;

    @Transactional
    public RFQResponseDTO createRFQ(RFQCreateRequestDTO dto) {
        User actor = securityUtil.getCurrentUser();
        if (dto.getDeadline().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleViolationException("Deadline must be in the future");
        }
        List<Vendor> vendors = vendorRepository.findAllById(dto.getInvitedVendorIds());
        if (vendors.size() != dto.getInvitedVendorIds().size()) {
            throw new BusinessRuleViolationException("One or more invited vendors not found");
        }
        for (Vendor v : vendors) {
            if (v.getStatus() != VendorStatus.APPROVED) {
                throw new BusinessRuleViolationException("Vendor " + v.getCompanyName() + " is not approved");
            }
        }

        RFQ rfq = RFQ.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .deadline(dto.getDeadline())
                .status(RFQStatus.OPEN)
                .revisionNumber(1)
                .createdBy(actor)
                .invitedVendors(vendors)
                .build();

        List<RFQLineItem> lineItems = dto.getLineItems().stream().map(li -> RFQLineItem.builder()
                .rfq(rfq)
                .itemName(li.getItemName())
                .itemDescription(li.getItemDescription())
                .quantity(li.getQuantity())
                .unit(li.getUnit())
                .build()).collect(Collectors.toList());
        rfq.setLineItems(lineItems);

        RFQ saved = rfqRepository.save(rfq);
        saved.setRfqNumber(generateRfqNumber(saved.getId()));
        saved = rfqRepository.save(saved);

        auditLogService.log(actor, AuditAction.CREATE, "RFQ", saved.getId(), null, saved.getRfqNumber(), null);

        for (Vendor v : vendors) {
            notificationService.createNotification(v.getUser().getId(),
                    "New RFQ Invitation",
                    "You have been invited to RFQ " + saved.getRfqNumber() + ": " + saved.getTitle(),
                    NotificationType.RFQ_ASSIGNMENT);
            emailService.sendRFQInvitationEmail(v.getContactEmail(), v.getCompanyName(),
                    saved.getTitle(), saved.getRfqNumber());
        }

        return toResponse(saved);
    }

    @Transactional
    public RFQResponseDTO updateRFQ(Long id, RFQUpdateRequestDTO dto) {
        RFQ rfq = rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", id));
        
        // US-05 AC #8: Editing disabled after award
        boolean isAwarded = rfqAwardRepository.existsByRfqId(rfq.getId());
        if (isAwarded) {
            throw new BusinessRuleViolationException("Cannot update RFQ after award has been made");
        }
        
        // US-05 AC #7: Editing allowed before deadline (only OPEN status)
        if (rfq.getStatus() != RFQStatus.OPEN) {
            throw new BusinessRuleViolationException("Only OPEN RFQs can be updated");
        }
        
        // US-05 AC #12: Prevent changes that corrupt submitted quotations
        boolean hasQuotations = rfq.getQuotations() != null && !rfq.getQuotations().isEmpty();
        
        // US-05 AC #4: Create snapshot before updating (previous version retrievable)
        createSnapshot(rfq);
        
        User actor = securityUtil.getCurrentUser();
        List<RFQRevisionHistory> revisions = new ArrayList<>();

        if (dto.getTitle() != null && !dto.getTitle().equals(rfq.getTitle())) {
            revisions.add(buildRevision(rfq, "title", rfq.getTitle(), dto.getTitle(), actor));
            rfq.setTitle(dto.getTitle());
        }
        if (dto.getDescription() != null && !dto.getDescription().equals(rfq.getDescription())) {
            revisions.add(buildRevision(rfq, "description",
                    rfq.getDescription(), dto.getDescription(), actor));
            rfq.setDescription(dto.getDescription());
        }
        if (dto.getDeadline() != null && !dto.getDeadline().equals(rfq.getDeadline())) {
            revisions.add(buildRevision(rfq, "deadline",
                    String.valueOf(rfq.getDeadline()), String.valueOf(dto.getDeadline()), actor));
            rfq.setDeadline(dto.getDeadline());
        }
        if (dto.getInvitedVendorIds() != null && !dto.getInvitedVendorIds().isEmpty()) {
            List<Vendor> vendors = vendorRepository.findAllById(dto.getInvitedVendorIds());
            revisions.add(buildRevision(rfq, "invitedVendors",
                    String.valueOf(rfq.getInvitedVendors().size()),
                    String.valueOf(vendors.size()), actor));
            rfq.setInvitedVendors(vendors);
        }
        if (dto.getLineItems() != null && !dto.getLineItems().isEmpty()) {
            // US-05 AC #12: Prevent deletion of line items if quotations exist
            if (hasQuotations) {
                throw new BusinessRuleViolationException(
                    "Cannot modify line items after quotations have been submitted. This would corrupt existing quotations.");
            }
            rfq.getLineItems().clear();
            for (RFQLineItemDTO li : dto.getLineItems()) {
                rfq.getLineItems().add(RFQLineItem.builder()
                        .rfq(rfq)
                        .itemName(li.getItemName())
                        .itemDescription(li.getItemDescription())
                        .quantity(li.getQuantity())
                        .unit(li.getUnit())
                        .build());
            }
            revisions.add(buildRevision(rfq, "lineItems", "modified", "modified", actor));
        }

        rfq.setRevisionNumber((rfq.getRevisionNumber() == null ? 1 : rfq.getRevisionNumber()) + 1);
        RFQ saved = rfqRepository.save(rfq);

        revisions.forEach(r -> r.setRevisionNumber(saved.getRevisionNumber()));
        revisionHistoryRepository.saveAll(revisions);

        auditLogService.log(actor, AuditAction.UPDATE, "RFQ", saved.getId(), null,
                "Revision " + saved.getRevisionNumber(), null);

        // US-05 AC #3: Vendors are notified on updates
        for (Vendor v : saved.getInvitedVendors()) {
            notificationService.createNotification(v.getUser().getId(),
                    "RFQ Updated",
                    "RFQ " + saved.getRfqNumber() + " has been updated. Revision " + saved.getRevisionNumber(),
                    NotificationType.RFQ_ASSIGNMENT);
            emailService.sendRFQUpdateEmail(v.getContactEmail(), v.getCompanyName(),
                    saved.getTitle(), saved.getRfqNumber(), saved.getRevisionNumber());
        }

        return toResponse(saved);
    }

    public RFQResponseDTO getRFQById(Long id) {
        RFQ rfq = rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", id));
        return toResponse(rfq);
    }

    public Page<RFQResponseDTO> getAllRFQs(RFQStatus status, Pageable pageable) {
        Page<RFQ> page = (status == null)
                ? rfqRepository.findAll(pageable)
                : rfqRepository.findByStatus(status, pageable);
        return page.map(this::toResponse);
    }

    public Page<RFQResponseDTO> getMyAssignedRFQs(Long vendorId, Pageable pageable) {
        return rfqRepository.findByInvitedVendorId(vendorId, pageable).map(this::toResponse);
    }

    public List<RFQRevisionResponseDTO> getRevisions(Long rfqId) {
        return revisionHistoryRepository.findByRfqIdOrderByChangedAtDesc(rfqId).stream()
                .map(r -> RFQRevisionResponseDTO.builder()
                        .id(r.getId())
                        .rfqId(r.getRfq().getId())
                        .revisionNumber(r.getRevisionNumber())
                        .changeDescription(r.getChangeDescription())
                        .changedField(r.getChangedField())
                        .oldValue(r.getOldValue())
                        .newValue(r.getNewValue())
                        .changedByName(r.getChangedBy() != null ? r.getChangedBy().getName() : null)
                        .changedAt(r.getChangedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public int closeExpiredRFQs() {
        List<RFQ> expired = rfqRepository.findByStatusAndDeadlineBefore(RFQStatus.OPEN, LocalDateTime.now());
        LocalDateTime now = LocalDateTime.now();
        for (RFQ r : expired) {
            r.setStatus(RFQStatus.CLOSED);
            r.setClosedAt(now);
            rfqRepository.save(r);
            notificationService.createNotification(r.getCreatedBy().getId(),
                    "RFQ Closed",
                    "RFQ " + r.getRfqNumber() + " auto-closed (deadline reached).",
                    NotificationType.GENERAL);
        }
        return expired.size();
    }

    public RFQ findEntity(Long id) {
        return rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", id));
    }

    public RFQResponseDTO toResponse(RFQ rfq) {
        boolean awarded = rfqAwardRepository.existsByRfqId(rfq.getId());
        List<VendorSummaryDTO> invited = rfq.getInvitedVendors() == null ? List.of()
                : rfq.getInvitedVendors().stream()
                .map(v -> VendorSummaryDTO.builder()
                        .id(v.getId())
                        .companyName(v.getCompanyName())
                        .status(v.getStatus())
                        .build())
                .collect(Collectors.toList());
        List<RFQLineItemResponseDTO> items = rfq.getLineItems() == null ? List.of()
                : rfq.getLineItems().stream()
                .map(li -> RFQLineItemResponseDTO.builder()
                        .id(li.getId())
                        .itemName(li.getItemName())
                        .itemDescription(li.getItemDescription())
                        .quantity(li.getQuantity())
                        .unit(li.getUnit())
                        .build())
                .collect(Collectors.toList());
        return RFQResponseDTO.builder()
                .id(rfq.getId())
                .rfqNumber(rfq.getRfqNumber())
                .title(rfq.getTitle())
                .description(rfq.getDescription())
                .deadline(rfq.getDeadline())
                .status(rfq.getStatus())
                .revisionNumber(rfq.getRevisionNumber())
                .createdById(rfq.getCreatedBy() != null ? rfq.getCreatedBy().getId() : null)
                .createdByName(rfq.getCreatedBy() != null ? rfq.getCreatedBy().getName() : null)
                .createdAt(rfq.getCreatedAt())
                .closedAt(rfq.getClosedAt())
                .lineItems(items)
                .invitedVendors(invited)
                .quotationCount(rfq.getQuotations() != null ? rfq.getQuotations().size() : 0)
                .awarded(awarded)
                .hasAttachment(rfq.getAttachmentPath() != null)
                .build();
    }

    private String generateRfqNumber(Long id) {
        return String.format("RFQ-%d-%05d", LocalDateTime.now().getYear(), id);
    }

    private RFQRevisionHistory buildRevision(RFQ rfq, String field, String oldVal, String newVal, User actor) {
        return RFQRevisionHistory.builder()
                .rfq(rfq)
                .changeDescription("Field updated: " + field)
                .changedField(field)
                .oldValue(oldVal)
                .newValue(newVal)
                .changedBy(actor)
                .build();
    }

    @Transactional
    public String uploadAttachment(Long rfqId, org.springframework.web.multipart.MultipartFile file) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));
        
        if (rfq.getStatus() != RFQStatus.OPEN) {
            throw new BusinessRuleViolationException("Cannot upload attachment to non-OPEN RFQ");
        }
        
        // US-05 AC #9: Attachment versioning - create snapshot before replacing
        if (rfq.getAttachmentPath() != null) {
            createSnapshot(rfq);
        }
        
        User actor = securityUtil.getCurrentUser();
        String path = fileStorageService.storeRFQAttachment(rfqId, file);
        
        // Delete old attachment if exists (old version preserved in snapshot)
        if (rfq.getAttachmentPath() != null) {
            fileStorageService.deleteFile(rfq.getAttachmentPath());
        }
        
        rfq.setAttachmentPath(path);
        rfq.setRevisionNumber((rfq.getRevisionNumber() == null ? 1 : rfq.getRevisionNumber()) + 1);
        rfqRepository.save(rfq);
        
        auditLogService.log(actor, AuditAction.UPDATE, "RFQ", rfqId, null, 
                "Attachment uploaded: " + file.getOriginalFilename(), null);
        
        return path;
    }

    public AttachmentDownloadResult downloadAttachment(Long rfqId) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));
        
        if (rfq.getAttachmentPath() == null) {
            throw new ResourceNotFoundException("No attachment found for RFQ", "id", rfqId);
        }
        
        return fileStorageService.loadFile(rfq.getAttachmentPath());
    }

    public List<RFQResponseDTO> findSimilarRFQs(String title) {
        // Find RFQs with similar titles (case-insensitive partial match)
        List<RFQ> similar = rfqRepository.findByTitleContainingIgnoreCase(title);
        return similar.stream()
                .filter(rfq -> rfq.getStatus() == RFQStatus.OPEN || rfq.getStatus() == RFQStatus.CLOSED)
                .limit(5)
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public static class AttachmentDownloadResult {
        private final org.springframework.core.io.Resource resource;
        private final String filename;

        public AttachmentDownloadResult(org.springframework.core.io.Resource resource, String filename) {
            this.resource = resource;
            this.filename = filename;
        }

        public org.springframework.core.io.Resource getResource() {
            return resource;
        }

        public String getFilename() {
            return filename;
        }
    }

    // US-05 AC #4: Create snapshot for previous version retrieval
    private void createSnapshot(RFQ rfq) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            
            String lineItemsJson = mapper.writeValueAsString(rfq.getLineItems().stream()
                    .map(li -> java.util.Map.of(
                            "itemName", li.getItemName(),
                            "itemDescription", li.getItemDescription() != null ? li.getItemDescription() : "",
                            "quantity", li.getQuantity(),
                            "unit", li.getUnit() != null ? li.getUnit() : ""
                    ))
                    .collect(Collectors.toList()));
            
            String vendorsJson = mapper.writeValueAsString(rfq.getInvitedVendors().stream()
                    .map(v -> java.util.Map.of(
                            "id", v.getId(),
                            "companyName", v.getCompanyName()
                    ))
                    .collect(Collectors.toList()));
            
            RFQSnapshot snapshot = RFQSnapshot.builder()
                    .rfqId(rfq.getId())
                    .rfqNumber(rfq.getRfqNumber())
                    .revisionNumber(rfq.getRevisionNumber())
                    .title(rfq.getTitle())
                    .description(rfq.getDescription())
                    .deadline(rfq.getDeadline())
                    .status(rfq.getStatus())
                    .attachmentPath(rfq.getAttachmentPath())
                    .lineItemsJson(lineItemsJson)
                    .invitedVendorsJson(vendorsJson)
                    .createdById(rfq.getCreatedBy() != null ? rfq.getCreatedBy().getId() : null)
                    .createdByName(rfq.getCreatedBy() != null ? rfq.getCreatedBy().getName() : null)
                    .build();
            
            rfqSnapshotRepository.save(snapshot);
        } catch (Exception ex) {
            // Log but don't fail the update
            System.err.println("Failed to create RFQ snapshot: " + ex.getMessage());
        }
    }

    // US-05 AC #4: Retrieve previous versions (read-only)
    public List<RFQSnapshot> getRFQSnapshots(Long rfqId) {
        return rfqSnapshotRepository.findByRfqIdOrderByRevisionNumberDesc(rfqId);
    }

    public RFQSnapshot getRFQSnapshotByRevision(Long rfqId, Integer revisionNumber) {
        return rfqSnapshotRepository.findByRfqIdAndRevisionNumber(rfqId, revisionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ Snapshot", "revision", revisionNumber));
    }
}
