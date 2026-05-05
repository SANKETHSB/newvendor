package com.infosys.vms.controller;

import com.infosys.vms.dto.request.EvaluationWeightRequestDTO;
import com.infosys.vms.dto.request.QuotationEvaluationRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.EvaluationWeightResponseDTO;
import com.infosys.vms.dto.response.QuotationComparisonResponseDTO;
import com.infosys.vms.dto.response.QuotationEvaluationResponseDTO;
import com.infosys.vms.service.QuotationEvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PROCUREMENT_MANAGER')")
public class QuotationEvaluationController {

    private final QuotationEvaluationService evaluationService;

    @PostMapping
    public ResponseEntity<ApiResponse<QuotationEvaluationResponseDTO>> evaluate(
            @Valid @RequestBody QuotationEvaluationRequestDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(evaluationService.evaluate(dto), "Evaluation saved"));
    }

    @GetMapping("/rfq/{rfqId}")
    public ResponseEntity<ApiResponse<List<QuotationEvaluationResponseDTO>>> getByRFQ(@PathVariable Long rfqId) {
        return ResponseEntity.ok(ApiResponse.success(evaluationService.getEvaluationsByRFQ(rfqId)));
    }

    @GetMapping("/rfq/{rfqId}/comparison")
    public ResponseEntity<ApiResponse<QuotationComparisonResponseDTO>> comparison(@PathVariable Long rfqId) {
        return ResponseEntity.ok(ApiResponse.success(evaluationService.getComparison(rfqId)));
    }

    @PostMapping("/rfq/{rfqId}/weights")
    public ResponseEntity<ApiResponse<EvaluationWeightResponseDTO>> weights(@PathVariable Long rfqId,
                                                                            @Valid @RequestBody EvaluationWeightRequestDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(evaluationService.configureWeights(rfqId, dto), "Weights configured"));
    }

    @PutMapping("/rfq/{rfqId}/recalculate")
    public ResponseEntity<ApiResponse<Void>> recalc(@PathVariable Long rfqId) {
        evaluationService.recalculateScores(rfqId);
        return ResponseEntity.ok(ApiResponse.ok("Scores recalculated"));
    }

    @GetMapping("/quotation/{quotationId}/attachment-preview")
    public ResponseEntity<ApiResponse<String>> getAttachmentInfo(@PathVariable Long quotationId) {
        // Returns attachment metadata for inline preview
        String info = evaluationService.getAttachmentPreviewInfo(quotationId);
        return ResponseEntity.ok(ApiResponse.success(info));
    }
}
