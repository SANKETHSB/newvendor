package com.infosys.vms.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQAwardResponseDTO {
    private Long id;
    private Long rfqId;
    private String rfqNumber;
    private String rfqTitle;
    private Long vendorId;
    private String vendorName;
    private Long quotationId;
    private BigDecimal awardedAmount;
    private String awardReason;
    private String awardedByName;
    private LocalDateTime awardedAt;
}
