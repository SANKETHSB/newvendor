package com.infosys.vms.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuotationEvaluationRequestDTO {
    @NotNull
    private Long quotationId;

    @PositiveOrZero
    @DecimalMax("10.0")
    private Double priceScore;

    @PositiveOrZero
    @DecimalMax("10.0")
    private Double qualityScore;

    @PositiveOrZero
    @DecimalMax("10.0")
    private Double deliveryScore;

    @PositiveOrZero
    @DecimalMax("10.0")
    private Double complianceScore;

    @NotBlank
    private String comments;
}
