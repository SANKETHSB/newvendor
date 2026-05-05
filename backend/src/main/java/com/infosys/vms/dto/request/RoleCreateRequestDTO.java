package com.infosys.vms.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleCreateRequestDTO {
    @NotBlank
    private String roleName;

    private List<Long> permissionIds;
}
