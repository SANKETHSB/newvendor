package com.infosys.vms.dto.response;

import com.infosys.vms.enums.PermissionAction;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionResponseDTO {
    private Long id;
    private String module;
    private PermissionAction action;
}
