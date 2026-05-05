package com.infosys.vms.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQUpdateRequestDTO {
    private String title;
    private String description;

    @Future(message = "Deadline must be in the future")
    private LocalDateTime deadline;

    @Valid
    private List<RFQLineItemDTO> lineItems;

    private List<Long> invitedVendorIds;
}
