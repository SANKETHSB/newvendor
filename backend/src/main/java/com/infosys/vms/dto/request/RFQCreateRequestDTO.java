package com.infosys.vms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQCreateRequestDTO {
    @NotBlank
    private String title;

    private String description;

    @NotNull
    @Future(message = "Deadline must be in the future")
    private LocalDateTime deadline;

    @NotEmpty(message = "At least one line item is required")
    @Valid
    private List<RFQLineItemDTO> lineItems;

    @NotEmpty(message = "At least one vendor must be invited")
    private List<Long> invitedVendorIds;
}
