package com.infosys.vms.service;

import com.infosys.vms.dto.request.POCreateRequestDTO;
import com.infosys.vms.dto.request.POStatusUpdateDTO;
import com.infosys.vms.dto.response.POLineItemResponseDTO;
import com.infosys.vms.dto.response.PurchaseOrderResponseDTO;
import com.infosys.vms.entity.*;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.NotificationType;
import com.infosys.vms.enums.POStatus;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.PurchaseOrderRepository;
import com.infosys.vms.repository.RFQAwardRepository;
import com.infosys.vms.util.SecurityUtil;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final RFQAwardRepository rfqAwardRepository;
    private final SecurityUtil securityUtil;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Transactional
    public PurchaseOrderResponseDTO generatePO(POCreateRequestDTO dto) {
        User actor = securityUtil.getCurrentUser();
        RFQAward award = rfqAwardRepository.findById(dto.getRfqAwardId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQAward", "id", dto.getRfqAwardId()));
        if (purchaseOrderRepository.findByRfqAwardId(award.getId()).isPresent()) {
            throw new BusinessRuleViolationException("Purchase order already generated for this award");
        }

        Quotation quotation = award.getAwardedQuotation();
        Vendor vendor = award.getAwardedVendor();

        PurchaseOrder po = PurchaseOrder.builder()
                .rfqAward(award)
                .vendor(vendor)
                .totalAmount(quotation.getGrandTotal() != null ? quotation.getGrandTotal() : quotation.getTotalPrice())
                .currency(quotation.getCurrency())
                .deliveryDate(dto.getDeliveryDate())
                .status(POStatus.GENERATED)
                .createdBy(actor)
                .build();

        List<POLineItem> items = quotation.getLineItems().stream().map(li -> POLineItem.builder()
                .purchaseOrder(po)
                .itemName(li.getRfqLineItem().getItemName())
                .quantity(li.getQuantity())
                .unitPrice(li.getUnitPrice())
                .lineTotal(li.getLineTotal() != null ? li.getLineTotal()
                        : li.getUnitPrice().multiply(BigDecimal.valueOf(li.getQuantity())))
                .build()).collect(Collectors.toList());
        po.setLineItems(items);

        PurchaseOrder saved = purchaseOrderRepository.save(po);
        saved.setPoNumber(generatePoNumber(saved.getId()));
        String pdfPath = generatePdf(saved);
        saved.setPdfFilePath(pdfPath);
        saved = purchaseOrderRepository.save(saved);

        auditLogService.log(actor, AuditAction.CREATE, "PurchaseOrder", saved.getId(),
                null, saved.getPoNumber(), null);

        notificationService.createNotification(vendor.getUser().getId(),
                "Purchase Order Issued",
                "PO " + saved.getPoNumber() + " has been issued.",
                NotificationType.PO_ISSUANCE);
        emailService.sendPOEmail(vendor.getContactEmail(), vendor.getCompanyName(), saved.getPoNumber());
        return toResponse(saved);
    }

    public PurchaseOrderResponseDTO getPOById(Long id) {
        return toResponse(findEntity(id));
    }

    public Page<PurchaseOrderResponseDTO> getAllPOs(POStatus status, Pageable pageable) {
        Page<PurchaseOrder> page = (status == null)
                ? purchaseOrderRepository.findAll(pageable)
                : purchaseOrderRepository.findByStatus(status, pageable);
        return page.map(this::toResponse);
    }

    @Transactional
    public PurchaseOrderResponseDTO updateStatus(Long id, POStatusUpdateDTO dto) {
        User actor = securityUtil.getCurrentUser();
        PurchaseOrder po = findEntity(id);
        POStatus oldStatus = po.getStatus();
        po.setStatus(dto.getStatus());
        PurchaseOrder saved = purchaseOrderRepository.save(po);
        auditLogService.log(actor, AuditAction.UPDATE, "PurchaseOrder", saved.getId(),
                oldStatus.name(), dto.getStatus().name(), null);
        return toResponse(saved);
    }

    public List<PurchaseOrderResponseDTO> getPOsByVendor(Long vendorId) {
        return purchaseOrderRepository.findByVendorId(vendorId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public byte[] downloadPdf(Long id) {
        PurchaseOrder po = findEntity(id);
        if (po.getPdfFilePath() == null) {
            String regenerated = generatePdf(po);
            po.setPdfFilePath(regenerated);
            purchaseOrderRepository.save(po);
        }
        try {
            return Files.readAllBytes(Paths.get(po.getPdfFilePath()));
        } catch (Exception ex) {
            throw new BusinessRuleViolationException("Failed to read PO PDF: " + ex.getMessage());
        }
    }

    public PurchaseOrder findEntity(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));
    }

    public PurchaseOrderResponseDTO toResponse(PurchaseOrder po) {
        List<POLineItemResponseDTO> items = po.getLineItems() == null ? List.of()
                : po.getLineItems().stream().map(li -> POLineItemResponseDTO.builder()
                .id(li.getId())
                .itemName(li.getItemName())
                .quantity(li.getQuantity())
                .unitPrice(li.getUnitPrice())
                .lineTotal(li.getLineTotal())
                .build()).collect(Collectors.toList());

        return PurchaseOrderResponseDTO.builder()
                .id(po.getId())
                .poNumber(po.getPoNumber())
                .rfqId(po.getRfqAward() != null ? po.getRfqAward().getRfq().getId() : null)
                .rfqTitle(po.getRfqAward() != null ? po.getRfqAward().getRfq().getTitle() : null)
                .vendorId(po.getVendor().getId())
                .vendorName(po.getVendor().getCompanyName())
                .totalAmount(po.getTotalAmount())
                .currency(po.getCurrency())
                .deliveryDate(po.getDeliveryDate())
                .status(po.getStatus())
                .createdByName(po.getCreatedBy() != null ? po.getCreatedBy().getName() : null)
                .createdAt(po.getCreatedAt())
                .lineItems(items)
                .build();
    }

    private String generatePoNumber(Long id) {
        return String.format("PO-%d-%05d", LocalDateTime.now().getYear(), id);
    }

    private String generatePdf(PurchaseOrder po) {
        try {
            Path dir = Paths.get(uploadDir, "purchase-orders").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String fileName = (po.getPoNumber() != null ? po.getPoNumber() : "PO-" + po.getId()) + ".pdf";
            Path filePath = dir.resolve(fileName);

            Document doc = new Document();
            PdfWriter.getInstance(doc, new FileOutputStream(filePath.toFile()));
            doc.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 11);

            Paragraph title = new Paragraph("PURCHASE ORDER", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(15f);
            doc.add(title);

            doc.add(new Paragraph("PO Number: " + po.getPoNumber(), headerFont));
            doc.add(new Paragraph("Vendor: " + po.getVendor().getCompanyName(), textFont));
            doc.add(new Paragraph("Currency: " + po.getCurrency(), textFont));
            doc.add(new Paragraph("Delivery Date: " + po.getDeliveryDate(), textFont));
            doc.add(new Paragraph("Status: " + po.getStatus(), textFont));
            doc.add(new Paragraph("Created: " + (po.getCreatedAt() == null ? LocalDateTime.now()
                    : po.getCreatedAt()).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), textFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            String[] cols = {"Item", "Qty", "Unit Price", "Line Total"};
            for (String c : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(c, headerFont));
                cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
                table.addCell(cell);
            }
            for (POLineItem li : po.getLineItems()) {
                table.addCell(new Phrase(li.getItemName(), textFont));
                table.addCell(new Phrase(String.valueOf(li.getQuantity()), textFont));
                table.addCell(new Phrase(li.getUnitPrice().toPlainString(), textFont));
                table.addCell(new Phrase(li.getLineTotal() == null ? "" : li.getLineTotal().toPlainString(), textFont));
            }
            doc.add(table);
            doc.add(new Paragraph(" "));
            Paragraph total = new Paragraph("Total: " + po.getTotalAmount() + " " + po.getCurrency(), headerFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            doc.add(total);
            doc.close();
            return filePath.toString();
        } catch (Exception ex) {
            log.error("PDF generation failed", ex);
            return null;
        }
    }
}
