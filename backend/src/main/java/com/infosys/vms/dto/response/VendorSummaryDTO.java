package com.infosys.vms.dto.response;

import com.infosys.vms.enums.VendorStatus;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorSummaryDTO {
    private Long id;
    private String companyName;
    private VendorStatus status;
}
