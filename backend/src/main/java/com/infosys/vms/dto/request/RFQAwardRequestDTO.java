package com.infosys.vms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQAwardRequestDTO {
    @NotNull
    private Long rfqId;

    @NotNull
    private Long vendorId;

    @NotNull
    private Long quotationId;

    @NotBlank
    private String awardReason;
}
