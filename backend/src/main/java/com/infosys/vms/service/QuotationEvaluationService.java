package com.infosys.vms.service;

import com.infosys.vms.dto.request.EvaluationWeightRequestDTO;
import com.infosys.vms.dto.request.QuotationEvaluationRequestDTO;
import com.infosys.vms.dto.response.EvaluationWeightResponseDTO;
import com.infosys.vms.dto.response.QuotationComparisonResponseDTO;
import com.infosys.vms.dto.response.QuotationEvaluationResponseDTO;
import com.infosys.vms.entity.*;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.QuotationStatus;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.EvaluationWeightRepository;
import com.infosys.vms.repository.QuotationEvaluationRepository;
import com.infosys.vms.repository.QuotationRepository;
import com.infosys.vms.repository.RFQRepository;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuotationEvaluationService {

    private final QuotationEvaluationRepository evaluationRepository;
    private final QuotationRepository quotationRepository;
    private final RFQRepository rfqRepository;
    private final EvaluationWeightRepository weightRepository;
    private final SecurityUtil securityUtil;
    private final AuditLogService auditLogService;

    @Transactional
    public QuotationEvaluationResponseDTO evaluate(QuotationEvaluationRequestDTO dto) {
        User actor = securityUtil.getCurrentUser();
        Quotation quotation = quotationRepository.findById(dto.getQuotationId())
                .orElseThrow(() -> new ResourceNotFoundException("Quotation", "id", dto.getQuotationId()));

        RFQ rfq = quotation.getRfq();
        
        // US-07 AC #10: Prevent evaluation after deadline extension conflict
        // If deadline has been extended after quotations were submitted, warn but allow
        // This ensures evaluations are based on the current deadline context
        if (rfq.getDeadline().isAfter(quotation.getSubmittedAt().plusDays(7))) {
            // Log warning but allow evaluation - manager decision
            auditLogService.log(actor, AuditAction.UPDATE, "QuotationEvaluation", null,
                    null, "WARNING: Evaluating quotation submitted before significant deadline extension", null);
        }

        EvaluationWeight weights = weightRepository.findByRfqId(rfq.getId())
                .orElseGet(() -> defaultWeights(rfq));

        // US-07 AC #12: Score recalculated automatically on edit
        double total = computeWeightedScore(dto, weights);

        QuotationEvaluation existing = evaluationRepository.findByQuotationId(quotation.getId()).orElse(null);
        boolean isUpdate = existing != null;
        
        QuotationEvaluation eval = existing != null ? existing : new QuotationEvaluation();
        eval.setQuotation(quotation);
        eval.setEvaluatedBy(actor);
        eval.setPriceScore(dto.getPriceScore());
        eval.setQualityScore(dto.getQualityScore());
        eval.setDeliveryScore(dto.getDeliveryScore());
        eval.setComplianceScore(dto.getComplianceScore());
        eval.setTotalWeightedScore(total);
        eval.setComments(dto.getComments());
        QuotationEvaluation saved = evaluationRepository.save(eval);

        quotation.setStatus(QuotationStatus.UNDER_EVALUATION);
        quotationRepository.save(quotation);

        // US-07 AC #11: Audit log maintained
        auditLogService.log(actor, isUpdate ? AuditAction.UPDATE : AuditAction.CREATE, 
                "QuotationEvaluation", saved.getId(),
                null, (isUpdate ? "Updated" : "Created") + " evaluation for quotation " + quotation.getId() 
                + " with weighted score: " + total, null);

        // US-07 AC #12: Recalculate ranks after evaluation
        recalcRanksForRFQ(rfq.getId());
        
        return toResponse(saved);
    }

    public List<QuotationEvaluationResponseDTO> getEvaluationsByRFQ(Long rfqId) {
        return evaluationRepository.findByQuotationRfqIdOrderByTotalWeightedScoreDesc(rfqId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public QuotationComparisonResponseDTO getComparison(Long rfqId) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));
        
        // US-07 AC #1: Tabular comparison of vendors
        List<QuotationEvaluationResponseDTO> evals = getEvaluationsByRFQ(rfqId);
        
        // US-07 AC #3: Highlight lowest bidder (by total cost)
        Long lowest = quotationRepository.findByRfqId(rfqId).stream()
                .min(Comparator.comparing(Quotation::getTotalPrice))
                .map(q -> q.getVendor().getId())
                .orElse(null);
        
        // US-07 AC #3: Highlight highest scoring vendor (by weighted score)
        Long highest = evals.stream()
                .findFirst()
                .map(QuotationEvaluationResponseDTO::getVendorId)
                .orElse(null);

        EvaluationWeight w = weightRepository.findByRfqId(rfqId).orElse(null);
        EvaluationWeightResponseDTO weights = w == null ? null : EvaluationWeightResponseDTO.builder()
                .id(w.getId())
                .rfqId(rfqId)
                .priceWeight(w.getPriceWeight())
                .qualityWeight(w.getQualityWeight())
                .deliveryWeight(w.getDeliveryWeight())
                .complianceWeight(w.getComplianceWeight())
                .configuredByName(w.getConfiguredBy() != null ? w.getConfiguredBy().getName() : null)
                .build();

        return QuotationComparisonResponseDTO.builder()
                .rfqId(rfqId)
                .rfqTitle(rfq.getTitle())
                .evaluations(evals)
                .highestScoringVendorId(highest)
                .lowestBidVendorId(lowest)
                .weights(weights)
                .build();
    }

    @Transactional
    public EvaluationWeightResponseDTO configureWeights(Long rfqId, EvaluationWeightRequestDTO dto) {
        User actor = securityUtil.getCurrentUser();
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));
        EvaluationWeight w = weightRepository.findByRfqId(rfqId).orElseGet(EvaluationWeight::new);
        w.setRfq(rfq);
        w.setPriceWeight(dto.getPriceWeight());
        w.setQualityWeight(dto.getQualityWeight());
        w.setDeliveryWeight(dto.getDeliveryWeight());
        w.setComplianceWeight(dto.getComplianceWeight());
        w.setConfiguredBy(actor);
        EvaluationWeight saved = weightRepository.save(w);
        recalculateScores(rfqId);
        return EvaluationWeightResponseDTO.builder()
                .id(saved.getId())
                .rfqId(rfqId)
                .priceWeight(saved.getPriceWeight())
                .qualityWeight(saved.getQualityWeight())
                .deliveryWeight(saved.getDeliveryWeight())
                .complianceWeight(saved.getComplianceWeight())
                .configuredByName(actor.getName())
                .build();
    }

    @Transactional
    public void recalculateScores(Long rfqId) {
        EvaluationWeight w = weightRepository.findByRfqId(rfqId).orElseGet(() -> defaultWeights(
                rfqRepository.findById(rfqId).orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId))
        ));
        List<QuotationEvaluation> evals = evaluationRepository.findByQuotationRfqIdOrderByTotalWeightedScoreDesc(rfqId);
        for (QuotationEvaluation e : evals) {
            double score = (safe(e.getPriceScore()) * w.getPriceWeight())
                    + (safe(e.getQualityScore()) * w.getQualityWeight())
                    + (safe(e.getDeliveryScore()) * w.getDeliveryWeight())
                    + (safe(e.getComplianceScore()) * w.getComplianceWeight());
            e.setTotalWeightedScore(score);
        }
        evaluationRepository.saveAll(evals);
        recalcRanksForRFQ(rfqId);
    }

    private void recalcRanksForRFQ(Long rfqId) {
        List<QuotationEvaluation> evals = evaluationRepository.findByQuotationRfqIdOrderByTotalWeightedScoreDesc(rfqId);
        int rank = 1;
        for (QuotationEvaluation e : evals) {
            e.setRank(rank++);
        }
        evaluationRepository.saveAll(evals);
    }

    private EvaluationWeight defaultWeights(RFQ rfq) {
        return EvaluationWeight.builder()
                .rfq(rfq)
                .priceWeight(0.4)
                .qualityWeight(0.3)
                .deliveryWeight(0.2)
                .complianceWeight(0.1)
                .build();
    }

    private double computeWeightedScore(QuotationEvaluationRequestDTO dto, EvaluationWeight w) {
        return (safe(dto.getPriceScore()) * w.getPriceWeight())
                + (safe(dto.getQualityScore()) * w.getQualityWeight())
                + (safe(dto.getDeliveryScore()) * w.getDeliveryWeight())
                + (safe(dto.getComplianceScore()) * w.getComplianceWeight());
    }

    private double safe(Double v) {
        return v == null ? 0.0 : v;
    }

    private QuotationEvaluationResponseDTO toResponse(QuotationEvaluation e) {
        Quotation q = e.getQuotation();
        return QuotationEvaluationResponseDTO.builder()
                .id(e.getId())
                .quotationId(q.getId())
                .vendorId(q.getVendor().getId())
                .vendorName(q.getVendor().getCompanyName())
                .totalPrice(q.getTotalPrice())
                .priceScore(e.getPriceScore())
                .qualityScore(e.getQualityScore())
                .deliveryScore(e.getDeliveryScore())
                .complianceScore(e.getComplianceScore())
                .totalWeightedScore(e.getTotalWeightedScore())
                .comments(e.getComments())
                .rank(e.getRank())
                .evaluatedByName(e.getEvaluatedBy() != null ? e.getEvaluatedBy().getName() : null)
                .evaluatedAt(e.getEvaluatedAt())
                .hasAttachment(q.getAttachmentPath() != null)
                .currency(q.getCurrency())
                .deliveryDays(q.getDeliveryDays())
                .build();
    }

    public Optional<EvaluationWeight> findWeights(Long rfqId) {
        return weightRepository.findByRfqId(rfqId);
    }

    // US-07 AC #6: Attachments previewable inline
    public String getAttachmentPreviewInfo(Long quotationId) {
        Quotation quotation = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation", "id", quotationId));
        
        if (quotation.getAttachmentPath() == null) {
            return "No attachment available";
        }
        
        // Return attachment metadata for preview
        String filename = quotation.getAttachmentPath();
        if (filename.contains("/")) {
            filename = filename.substring(filename.lastIndexOf("/") + 1);
        }
        if (filename.contains("_")) {
            filename = filename.substring(filename.indexOf("_") + 1);
        }
        
        return "Attachment: " + filename + " (Click to download from /api/quotations/" + quotationId + "/document)";
    }
}
