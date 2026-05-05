package com.infosys.vms.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationWeightRequestDTO {
    @NotNull
    @Positive
    private Double priceWeight;

    @NotNull
    @Positive
    private Double qualityWeight;

    @NotNull
    @Positive
    private Double deliveryWeight;

    @NotNull
    @Positive
    private Double complianceWeight;
}
