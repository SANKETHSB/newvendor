package com.infosys.vms.dto.response;

import lombok.*;

/**
 * Aggregate metrics on how long vendor approvals take, from registration to approval.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalTimeMetricsDTO {
    private int sampleSize;
    private double averageHours;
    private double medianHours;
}
