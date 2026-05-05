package com.infosys.vms.service;

import com.infosys.vms.entity.AuditLog;
import com.infosys.vms.entity.PurchaseOrder;
import com.infosys.vms.entity.Quotation;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.PurchaseOrderRepository;
import com.infosys.vms.repository.QuotationRepository;
import com.infosys.vms.repository.RFQRepository;
import com.infosys.vms.repository.VendorRepository;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ExportService {

    private final VendorRepository vendorRepository;
    private final RFQRepository rfqRepository;
    private final QuotationRepository quotationRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final AuditLogService auditLogService;

    public byte[] exportVendorsToCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Company Name,GST,Registration ID,Contact Email,Status,Compliant,Performance Rating,Registered At\n");
        for (Vendor v : vendorRepository.findAll()) {
            sb.append(v.getId()).append(",")
                    .append(escape(v.getCompanyName())).append(",")
                    .append(v.getGstNumber()).append(",")
                    .append(v.getRegistrationId()).append(",")
                    .append(v.getContactEmail()).append(",")
                    .append(v.getStatus()).append(",")
                    .append(v.getIsCompliant()).append(",")
                    .append(v.getPerformanceRating() == null ? "" : v.getPerformanceRating()).append(",")
                    .append(v.getRegisteredAt()).append("\n");
        }
        return sb.toString().getBytes();
    }

    public byte[] exportVendorsToExcel() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Vendors");
            Row header = sheet.createRow(0);
            String[] cols = {"ID", "Company Name", "GST", "Registration ID", "Contact Email",
                    "Status", "Compliant", "Performance Rating", "Registered At"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = header.createCell(i);
                c.setCellValue(cols[i]);
            }
            int r = 1;
            for (Vendor v : vendorRepository.findAll()) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(v.getId());
                row.createCell(1).setCellValue(v.getCompanyName());
                row.createCell(2).setCellValue(v.getGstNumber());
                row.createCell(3).setCellValue(v.getRegistrationId());
                row.createCell(4).setCellValue(v.getContactEmail());
                row.createCell(5).setCellValue(v.getStatus().name());
                row.createCell(6).setCellValue(Boolean.TRUE.equals(v.getIsCompliant()));
                row.createCell(7).setCellValue(v.getPerformanceRating() == null ? 0 : v.getPerformanceRating());
                row.createCell(8).setCellValue(String.valueOf(v.getRegisteredAt()));
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Vendor excel export failed", e);
            throw new RuntimeException("Export failed: " + e.getMessage());
        }
    }

    public byte[] exportRFQComparisonToPdf(Long rfqId) {
        var rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 11);

            Paragraph title = new Paragraph("RFQ Comparison Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);
            doc.add(new Paragraph("RFQ: " + rfq.getRfqNumber() + " - " + rfq.getTitle(), textFont));
            doc.add(new Paragraph("Generated: " + LocalDateTime.now(), textFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            String[] cols = {"Vendor", "Total Price", "Currency", "Delivery Days", "Status"};
            for (String c : cols) {
                table.addCell(new PdfPCell(new Phrase(c, headerFont)));
            }
            for (Quotation q : quotationRepository.findByRfqId(rfqId)) {
                table.addCell(new Phrase(q.getVendor().getCompanyName(), textFont));
                table.addCell(new Phrase(String.valueOf(q.getTotalPrice()), textFont));
                table.addCell(new Phrase(q.getCurrency(), textFont));
                table.addCell(new Phrase(String.valueOf(q.getDeliveryDays()), textFont));
                table.addCell(new Phrase(q.getStatus().name(), textFont));
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("PDF export failed", e);
            throw new RuntimeException("PDF export failed: " + e.getMessage());
        }
    }

    public byte[] exportPOHistoryToCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("PO Number,Vendor,Total Amount,Currency,Delivery Date,Status,Created At\n");
        for (PurchaseOrder po : purchaseOrderRepository.findAll()) {
            sb.append(po.getPoNumber()).append(",")
                    .append(escape(po.getVendor().getCompanyName())).append(",")
                    .append(po.getTotalAmount()).append(",")
                    .append(po.getCurrency()).append(",")
                    .append(po.getDeliveryDate()).append(",")
                    .append(po.getStatus()).append(",")
                    .append(po.getCreatedAt()).append("\n");
        }
        return sb.toString().getBytes();
    }

    public byte[] exportAuditLogsToCsv(String entityType, Long userId, AuditAction action,
                                       LocalDateTime from, LocalDateTime to) {
        List<AuditLog> logs = auditLogService.getAllForExport(entityType, userId, action, from, to);
        StringBuilder sb = new StringBuilder();
        sb.append("ID,User ID,User Name,Action,Entity Type,Entity ID,Old Value,New Value,IP,Timestamp\n");
        for (AuditLog l : logs) {
            sb.append(l.getId()).append(",")
                    .append(l.getUserId()).append(",")
                    .append(escape(l.getUserName())).append(",")
                    .append(l.getAction()).append(",")
                    .append(l.getEntityType()).append(",")
                    .append(l.getEntityId() == null ? "" : l.getEntityId()).append(",")
                    .append(escape(l.getOldValue())).append(",")
                    .append(escape(l.getNewValue())).append(",")
                    .append(l.getIpAddress() == null ? "" : l.getIpAddress()).append(",")
                    .append(l.getTimestamp()).append("\n");
        }
        return sb.toString().getBytes();
    }

    private String escape(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    // US-05 AC #10: RFQ revision exportable
    public byte[] exportRFQRevisionsToPdf(Long rfqId) {
        var rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));
        var revisions = rfqService.getRevisions(rfqId);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

            Paragraph title = new Paragraph("RFQ Revision History", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("RFQ Number: " + rfq.getRfqNumber(), headerFont));
            doc.add(new Paragraph("Title: " + rfq.getTitle(), normalFont));
            doc.add(new Paragraph("Current Revision: " + rfq.getRevisionNumber(), normalFont));
            doc.add(new Paragraph("Generated: " + LocalDateTime.now(), normalFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            table.setWidths(new int[]{10, 15, 20, 20, 20, 15});

            addTableHeader(table, "Rev #", headerFont);
            addTableHeader(table, "Field", headerFont);
            addTableHeader(table, "Old Value", headerFont);
            addTableHeader(table, "New Value", headerFont);
            addTableHeader(table, "Changed By", headerFont);
            addTableHeader(table, "Changed At", headerFont);

            for (var rev : revisions) {
                addTableCell(table, String.valueOf(rev.getRevisionNumber()), normalFont);
                addTableCell(table, rev.getChangedField(), normalFont);
                addTableCell(table, truncate(rev.getOldValue(), 50), normalFont);
                addTableCell(table, truncate(rev.getNewValue(), 50), normalFont);
                addTableCell(table, rev.getChangedByName(), normalFont);
                addTableCell(table, rev.getChangedAt().toString(), normalFont);
            }

            doc.add(table);
            doc.close();

            auditLogService.log(null, AuditAction.EXPORT, "RFQ_REVISIONS", rfqId, null,
                    "Exported revision history for " + rfq.getRfqNumber(), null);

            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed to export RFQ revisions", ex);
            throw new RuntimeException("Failed to export RFQ revisions: " + ex.getMessage());
        }
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() > maxLen ? s.substring(0, maxLen) + "..." : s;
    }

    private void addTableHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        table.addCell(cell);
    }

    private final RFQService rfqService;
}
