package com.infosys.vms.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorAnalyticsResponseDTO {
    private Long vendorId;
    private String companyName;
    private Integer totalRFQsParticipated;
    private Integer totalRFQsWon;
    private Double winRatio;
    private BigDecimal averageBidAmount;
    private Double onTimeFulfillmentRate;
    private Double performanceRating;
}
