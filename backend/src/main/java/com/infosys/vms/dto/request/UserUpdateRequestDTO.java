package com.infosys.vms.dto.request;

import com.infosys.vms.enums.UserRole;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequestDTO {
    private String name;
    private Boolean isActive;
    private UserRole role;
}
