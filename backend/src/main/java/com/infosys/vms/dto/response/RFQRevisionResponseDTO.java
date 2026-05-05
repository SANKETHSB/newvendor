package com.infosys.vms.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RFQRevisionResponseDTO {
    private Long id;
    private Long rfqId;
    private Integer revisionNumber;
    private String changeDescription;
    private String changedField;
    private String oldValue;
    private String newValue;
    private String changedByName;
    private LocalDateTime changedAt;
}
