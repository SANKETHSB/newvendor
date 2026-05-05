package com.infosys.vms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuotationSubmitRequestDTO {
    @NotNull
    private Long rfqId;

    @NotNull
    @Positive
    private BigDecimal totalPrice;

    @NotBlank
    private String currency;

    @NotNull
    @PositiveOrZero
    private BigDecimal taxAmount;

    private String termsAndConditions;

    @Positive
    private Integer deliveryDays;

    @NotEmpty
    @Valid
    private List<QuotationLineItemDTO> lineItems;
}
