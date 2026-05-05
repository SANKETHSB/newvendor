package com.infosys.vms.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationWeightResponseDTO {
    private Long id;
    private Long rfqId;
    private Double priceWeight;
    private Double qualityWeight;
    private Double deliveryWeight;
    private Double complianceWeight;
    private String configuredByName;
}
