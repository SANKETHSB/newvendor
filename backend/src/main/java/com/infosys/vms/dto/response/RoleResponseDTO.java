package com.infosys.vms.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleResponseDTO {
    private Long id;
    private String roleName;
    private Boolean isSystemDefault;
    private List<PermissionResponseDTO> permissions;
}
