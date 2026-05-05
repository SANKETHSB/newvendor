package com.infosys.vms.dto.response;

import com.infosys.vms.enums.RFQStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQResponseDTO {
    private Long id;
    private String rfqNumber;
    private String title;
    private String description;
    private LocalDateTime deadline;
    private RFQStatus status;
    private Integer revisionNumber;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
    private List<RFQLineItemResponseDTO> lineItems;
    private List<VendorSummaryDTO> invitedVendors;
    private Integer quotationCount;
    private Boolean awarded;
    private Boolean hasAttachment;
}
