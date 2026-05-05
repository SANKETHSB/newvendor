package com.infosys.vms.service;

import com.infosys.vms.dto.request.QuotationLineItemDTO;
import com.infosys.vms.dto.request.QuotationSubmitRequestDTO;
import com.infosys.vms.dto.response.QuotationLineItemResponseDTO;
import com.infosys.vms.dto.response.QuotationResponseDTO;
import com.infosys.vms.entity.*;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.QuotationStatus;
import com.infosys.vms.enums.RFQStatus;
import com.infosys.vms.enums.VendorStatus;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.DeadlineExpiredException;
import com.infosys.vms.exception.DuplicateResourceException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.QuotationRepository;
import com.infosys.vms.repository.RFQLineItemRepository;
import com.infosys.vms.repository.RFQRepository;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuotationService {

    private final QuotationRepository quotationRepository;
    private final RFQRepository rfqRepository;
    private final VendorRepository vendorRepository;
    private final RFQLineItemRepository rfqLineItemRepository;
    private final SecurityUtil securityUtil;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final FileStorageService fileStorageService;
    private final com.infosys.vms.repository.RFQAwardRepository rfqAwardRepository;

    @Transactional
    public QuotationResponseDTO submitQuotation(QuotationSubmitRequestDTO dto) {
        User actor = securityUtil.getCurrentUser();
        Vendor vendor = vendorRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile found for current user"));

        // US-02 AC #11: pending/rejected/non-compliant vendors cannot participate in RFQs.
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new UnauthorizedAccessException(
                    "Your vendor account is " + vendor.getStatus().name().toLowerCase().replace('_', ' ')
                            + ". You cannot submit quotations until an admin approves your registration.");
        }

        RFQ rfq = rfqRepository.findById(dto.getRfqId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", dto.getRfqId()));

        if (rfq.getStatus() != RFQStatus.OPEN) {
            throw new BusinessRuleViolationException("RFQ is not open for quotations");
        }
        
        // US-06 AC #1 & #5: Submission only before deadline, late submissions automatically rejected
        if (rfq.getDeadline().isBefore(LocalDateTime.now())) {
            throw new DeadlineExpiredException("RFQ submission deadline has passed. Late submissions are automatically rejected.");
        }
        
        boolean invited = rfq.getInvitedVendors().stream().anyMatch(v -> v.getId().equals(vendor.getId()));
        if (!invited) {
            throw new UnauthorizedAccessException("You are not invited to this RFQ");
        }
        
        // US-06 AC #12: System prevents duplicate vendor submissions after award
        boolean isAwarded = rfqAwardRepository.existsByRfqId(rfq.getId());
        if (isAwarded) {
            throw new BusinessRuleViolationException("Cannot submit quotation after RFQ has been awarded");
        }
        
        // US-06 AC #6: Overwriting previous submission allowed before deadline
        Quotation existingQuotation = quotationRepository.findByRfqIdAndVendorId(rfq.getId(), vendor.getId())
                .orElse(null);
        
        boolean isUpdate = existingQuotation != null;
        Quotation quotation;
        
        if (isUpdate) {
            // Update existing quotation
            quotation = existingQuotation;
            quotation.setTotalPrice(dto.getTotalPrice());
            quotation.setCurrency(dto.getCurrency());
            quotation.setTaxAmount(dto.getTaxAmount());
            quotation.setGrandTotal(dto.getTotalPrice().add(dto.getTaxAmount()));
            quotation.setTermsAndConditions(dto.getTermsAndConditions());
            quotation.setDeliveryDays(dto.getDeliveryDays());
            quotation.setStatus(QuotationStatus.SUBMITTED);
            
            // Clear and rebuild line items
            quotation.getLineItems().clear();
        } else {
            // Create new quotation
            quotation = Quotation.builder()
                    .rfq(rfq)
                    .vendor(vendor)
                    .totalPrice(dto.getTotalPrice())
                    .currency(dto.getCurrency())
                    .taxAmount(dto.getTaxAmount())
                    .grandTotal(dto.getTotalPrice().add(dto.getTaxAmount()))
                    .termsAndConditions(dto.getTermsAndConditions())
                    .deliveryDays(dto.getDeliveryDays())
                    .status(QuotationStatus.SUBMITTED)
                    .build();
        }

        List<QuotationLineItem> items = dto.getLineItems().stream().map(li -> {
            RFQLineItem rfqLi = rfqLineItemRepository.findById(li.getRfqLineItemId())
                    .orElseThrow(() -> new ResourceNotFoundException("RFQLineItem", "id", li.getRfqLineItemId()));
            BigDecimal lineTotal = li.getUnitPrice().multiply(BigDecimal.valueOf(li.getQuantity()));
            return QuotationLineItem.builder()
                    .quotation(quotation)
                    .rfqLineItem(rfqLi)
                    .unitPrice(li.getUnitPrice())
                    .quantity(li.getQuantity())
                    .lineTotal(lineTotal)
                    .build();
        }).collect(Collectors.toList());
        
        if (isUpdate) {
            quotation.getLineItems().addAll(items);
        } else {
            quotation.setLineItems(items);
        }

        Quotation saved = quotationRepository.save(quotation);
        
        // US-06 AC #8: Submission action logged
        auditLogService.log(actor, isUpdate ? AuditAction.UPDATE : AuditAction.CREATE, 
                "Quotation", saved.getId(),
                null, (isUpdate ? "Updated" : "Submitted") + " for RFQ " + rfq.getRfqNumber(), null);
        
        // US-06 AC #7: Confirmation email sent
        emailService.sendQuotationConfirmationEmail(vendor.getContactEmail(), vendor.getCompanyName(),
                rfq.getTitle(), rfq.getRfqNumber(), isUpdate);
        
        // Send notification
        notificationService.createNotification(vendor.getUser().getId(),
                isUpdate ? "Quotation Updated" : "Quotation Submitted",
                "Your quotation for RFQ " + rfq.getRfqNumber() + " has been " + (isUpdate ? "updated" : "submitted") + " successfully.",
                com.infosys.vms.enums.NotificationType.GENERAL);
        
        return toResponse(saved);
    }

    public List<QuotationResponseDTO> getQuotationsByRFQ(Long rfqId) {
        return quotationRepository.findByRfqId(rfqId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public QuotationResponseDTO getQuotationById(Long id) {
        Quotation q = quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation", "id", id));
        return toResponse(q);
    }

    public List<QuotationResponseDTO> getMyQuotations(Long vendorId) {
        return quotationRepository.findByVendorId(vendorId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public Quotation findEntity(Long id) {
        return quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation", "id", id));
    }

    // US-06 AC #4: Supporting documents required
    @Transactional
    public String uploadSupportingDocument(Long quotationId, org.springframework.web.multipart.MultipartFile file) {
        Quotation quotation = findEntity(quotationId);
        User actor = securityUtil.getCurrentUser();
        
        // Verify ownership
        Vendor vendor = vendorRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new UnauthorizedAccessException("No vendor profile found"));
        if (!quotation.getVendor().getId().equals(vendor.getId())) {
            throw new UnauthorizedAccessException("You can only upload documents to your own quotations");
        }
        
        // US-06 AC #9: File integrity verified (file type, size, content validation)
        String path = fileStorageService.storeQuotationDocument(quotationId, file);
        
        // Delete old document if exists
        if (quotation.getAttachmentPath() != null) {
            fileStorageService.deleteFile(quotation.getAttachmentPath());
        }
        
        quotation.setAttachmentPath(path);
        quotationRepository.save(quotation);
        
        auditLogService.log(actor, AuditAction.UPDATE, "Quotation", quotationId, null,
                "Supporting document uploaded: " + file.getOriginalFilename(), null);
        
        return path;
    }

    public RFQService.AttachmentDownloadResult downloadSupportingDocument(Long quotationId) {
        Quotation quotation = findEntity(quotationId);
        
        if (quotation.getAttachmentPath() == null) {
            throw new ResourceNotFoundException("No supporting document found for quotation", "id", quotationId);
        }
        
        return fileStorageService.loadFile(quotation.getAttachmentPath());
    }

    public QuotationResponseDTO toResponse(Quotation q) {
        List<QuotationLineItemResponseDTO> items = q.getLineItems() == null ? List.of()
                : q.getLineItems().stream().map(li -> QuotationLineItemResponseDTO.builder()
                .id(li.getId())
                .rfqLineItemId(li.getRfqLineItem().getId())
                .itemName(li.getRfqLineItem().getItemName())
                .unitPrice(li.getUnitPrice())
                .quantity(li.getQuantity())
                .lineTotal(li.getLineTotal())
                .build()).collect(Collectors.toList());

        return QuotationResponseDTO.builder()
                .id(q.getId())
                .rfqId(q.getRfq().getId())
                .rfqNumber(q.getRfq().getRfqNumber())
                .rfqTitle(q.getRfq().getTitle())
                .vendorId(q.getVendor().getId())
                .vendorName(q.getVendor().getCompanyName())
                .totalPrice(q.getTotalPrice())
                .currency(q.getCurrency())
                .taxAmount(q.getTaxAmount())
                .grandTotal(q.getGrandTotal())
                .termsAndConditions(q.getTermsAndConditions())
                .deliveryDays(q.getDeliveryDays())
                .status(q.getStatus())
                .submittedAt(q.getSubmittedAt())
                .lineItems(items)
                .hasAttachment(q.getAttachmentPath() != null)
                .build();
    }
}
