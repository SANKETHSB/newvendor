package com.infosys.vms.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceSummaryDTO {
    private Long totalVendors;
    private Long compliantVendors;
    private Long nonCompliantVendors;
    private Long expiringSoonDocs;
    private Long expiredDocs;
    private Long validDocs;
}
