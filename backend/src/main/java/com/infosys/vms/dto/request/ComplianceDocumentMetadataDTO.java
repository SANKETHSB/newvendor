package com.infosys.vms.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceDocumentMetadataDTO {
    @NotBlank
    private String documentName;

    @NotNull
    private LocalDate issueDate;

    @NotNull
    @Future
    private LocalDate expiryDate;
}
