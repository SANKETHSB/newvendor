package com.infosys.vms.dto.response;

import com.infosys.vms.enums.VendorStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorResponseDTO {
    private Long id;
    private Long userId;
    private String userName;
    private String companyName;
    private String gstNumber;
    private String registrationId;
    private String contactEmail;
    private String contactPhone;
    private String address;
    private VendorStatus status;
    private Boolean isCompliant;
    private Double performanceRating;
    private LocalDateTime registeredAt;
    private List<ComplianceDocumentResponseDTO> complianceDocuments;
}
