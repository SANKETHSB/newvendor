package com.infosys.vms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQLineItemDTO {
    @NotBlank
    private String itemName;

    private String itemDescription;

    @NotNull
    @Positive
    private Integer quantity;

    private String unit;
}
