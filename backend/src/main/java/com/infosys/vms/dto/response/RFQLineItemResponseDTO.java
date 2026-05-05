package com.infosys.vms.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQLineItemResponseDTO {
    private Long id;
    private String itemName;
    private String itemDescription;
    private Integer quantity;
    private String unit;
}
