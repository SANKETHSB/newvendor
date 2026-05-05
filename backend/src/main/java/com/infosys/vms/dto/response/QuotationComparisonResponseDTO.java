package com.infosys.vms.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuotationComparisonResponseDTO {
    private Long rfqId;
    private String rfqTitle;
    private List<QuotationEvaluationResponseDTO> evaluations;
    private Long lowestBidVendorId;
    private Long highestScoringVendorId;
    private EvaluationWeightResponseDTO weights;
}
