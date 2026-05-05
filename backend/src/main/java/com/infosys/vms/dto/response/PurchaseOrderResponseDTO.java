package com.infosys.vms.dto.response;

import com.infosys.vms.enums.POStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrderResponseDTO {
    private Long id;
    private String poNumber;
    private Long rfqId;
    private String rfqTitle;
    private Long vendorId;
    private String vendorName;
    private BigDecimal totalAmount;
    private String currency;
    private LocalDate deliveryDate;
    private POStatus status;
    private String createdByName;
    private LocalDateTime createdAt;
    private List<POLineItemResponseDTO> lineItems;
}
