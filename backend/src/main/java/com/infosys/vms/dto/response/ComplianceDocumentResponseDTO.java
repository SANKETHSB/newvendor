package com.infosys.vms.dto.response;

import com.infosys.vms.enums.ComplianceStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceDocumentResponseDTO {
    private Long id;
    private Long vendorId;
    private String documentName;
    private String fileType;
    private Long fileSize;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private Integer version;
    private ComplianceStatus complianceStatus;
    private LocalDateTime uploadedAt;
}
