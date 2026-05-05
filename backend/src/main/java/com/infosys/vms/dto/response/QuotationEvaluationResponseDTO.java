package com.infosys.vms.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuotationEvaluationResponseDTO {
    private Long id;
    private Long quotationId;
    private Long vendorId;
    private String vendorName;
    private BigDecimal totalPrice;
    private Double priceScore;
    private Double qualityScore;
    private Double deliveryScore;
    private Double complianceScore;
    private Double totalWeightedScore;
    private String comments;
    private Integer rank;
    private String evaluatedByName;
    private LocalDateTime evaluatedAt;
    private Boolean hasAttachment;
    private String currency;
    private Integer deliveryDays;
}
