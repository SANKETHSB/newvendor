package com.infosys.vms.dto.response;

import com.infosys.vms.enums.QuotationStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuotationResponseDTO {
    private Long id;
    private Long rfqId;
    private String rfqNumber;
    private String rfqTitle;
    private Long vendorId;
    private String vendorName;
    private BigDecimal totalPrice;
    private String currency;
    private BigDecimal taxAmount;
    private BigDecimal grandTotal;
    private String termsAndConditions;
    private Integer deliveryDays;
    private QuotationStatus status;
    private LocalDateTime submittedAt;
    private List<QuotationLineItemResponseDTO> lineItems;
    private Boolean hasAttachment;
}
