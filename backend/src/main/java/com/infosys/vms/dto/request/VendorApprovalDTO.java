package com.infosys.vms.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorApprovalDTO {
    @NotBlank(message = "Comments are required")
    private String comments;
}
