package com.infosys.vms.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcurementDashboardDTO {
    private Long totalVendors;
    private Long pendingApprovals;
    private Long approvedVendors;
    private Long openRFQs;
    private Long closedRFQs;
    private Long awardedRFQs;
    private Long totalPOs;
    private BigDecimal totalSpend;
    private Double averageRFQCycleTimeDays;
    private Long unreadNotifications;
}
