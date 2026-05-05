package com.infosys.vms.dto.response;

import lombok.*;

import java.time.LocalDateTime;

/**
 * One row of a vendor's approval history, sourced from the immutable audit log.
 * Includes register/approve/reject transitions and the responsible actor.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalHistoryEntryDTO {
    private LocalDateTime timestamp;
    private String action;       // REGISTER | APPROVE | REJECT
    private Long actorUserId;    // 0 for anonymous (self-registration)
    private String actorName;
    private String fromStatus;   // may be null
    private String toStatus;     // may be null
}
