package com.infosys.vms.service;

import com.infosys.vms.dto.request.RFQAwardRequestDTO;
import com.infosys.vms.dto.response.RFQAwardResponseDTO;
import com.infosys.vms.entity.*;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.NotificationType;
import com.infosys.vms.enums.QuotationStatus;
import com.infosys.vms.enums.RFQStatus;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.*;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RFQAwardService {

    private final RFQAwardRepository rfqAwardRepository;
    private final RFQRepository rfqRepository;
    private final QuotationRepository quotationRepository;
    private final VendorRepository vendorRepository;
    private final SecurityUtil securityUtil;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Transactional
    public RFQAwardResponseDTO awardRFQ(RFQAwardRequestDTO dto) {
        User actor = securityUtil.getCurrentUser();
        RFQ rfq = rfqRepository.findById(dto.getRfqId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", dto.getRfqId()));
        if (rfq.getStatus() == RFQStatus.AWARDED) {
            throw new BusinessRuleViolationException("RFQ already awarded");
        }
        if (rfqAwardRepository.existsByRfqId(rfq.getId())) {
            throw new BusinessRuleViolationException("RFQ already has an award");
        }
        Vendor vendor = vendorRepository.findById(dto.getVendorId())
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", dto.getVendorId()));
        Quotation quotation = quotationRepository.findById(dto.getQuotationId())
                .orElseThrow(() -> new ResourceNotFoundException("Quotation", "id", dto.getQuotationId()));
        if (!quotation.getRfq().getId().equals(rfq.getId())) {
            throw new BusinessRuleViolationException("Quotation does not belong to this RFQ");
        }
        if (!quotation.getVendor().getId().equals(vendor.getId())) {
            throw new BusinessRuleViolationException("Quotation does not belong to the awarded vendor");
        }

        RFQAward award = RFQAward.builder()
                .rfq(rfq)
                .awardedVendor(vendor)
                .awardedQuotation(quotation)
                .awardReason(dto.getAwardReason())
                .awardedBy(actor)
                .build();
        RFQAward saved = rfqAwardRepository.save(award);

        rfq.setStatus(RFQStatus.AWARDED);
        rfq.setClosedAt(LocalDateTime.now());
        rfqRepository.save(rfq);

        quotation.setStatus(QuotationStatus.ACCEPTED);
        quotationRepository.save(quotation);

        for (Quotation other : quotationRepository.findByRfqId(rfq.getId())) {
            if (!other.getId().equals(quotation.getId()) && other.getStatus() != QuotationStatus.REJECTED) {
                other.setStatus(QuotationStatus.REJECTED);
                quotationRepository.save(other);
            }
        }

        auditLogService.log(actor, AuditAction.AWARD, "RFQ", rfq.getId(), null,
                "Awarded to vendor " + vendor.getCompanyName(), null);

        for (Vendor v : rfq.getInvitedVendors()) {
            boolean isWinner = v.getId().equals(vendor.getId());
            notificationService.createNotification(v.getUser().getId(),
                    isWinner ? "Congratulations! RFQ Awarded" : "RFQ Award Decision",
                    isWinner
                            ? "You have been awarded RFQ " + rfq.getRfqNumber()
                            : "RFQ " + rfq.getRfqNumber() + " was awarded to another vendor.",
                    NotificationType.RFQ_AWARD);
            emailService.sendAwardNotificationEmail(v.getContactEmail(), v.getCompanyName(),
                    rfq.getTitle(), isWinner);
        }

        return toResponse(saved);
    }

    public RFQAwardResponseDTO getAwardByRFQ(Long rfqId) {
        RFQAward award = rfqAwardRepository.findByRfqId(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQAward", "rfqId", rfqId));
        return toResponse(award);
    }

    public RFQAward findEntity(Long id) {
        return rfqAwardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQAward", "id", id));
    }

    private RFQAwardResponseDTO toResponse(RFQAward a) {
        return RFQAwardResponseDTO.builder()
                .id(a.getId())
                .rfqId(a.getRfq().getId())
                .rfqNumber(a.getRfq().getRfqNumber())
                .rfqTitle(a.getRfq().getTitle())
                .vendorId(a.getAwardedVendor().getId())
                .vendorName(a.getAwardedVendor().getCompanyName())
                .quotationId(a.getAwardedQuotation().getId())
                .awardedAmount(a.getAwardedQuotation().getGrandTotal())
                .awardReason(a.getAwardReason())
                .awardedByName(a.getAwardedBy() != null ? a.getAwardedBy().getName() : null)
                .awardedAt(a.getAwardedAt())
                .build();
    }
}
