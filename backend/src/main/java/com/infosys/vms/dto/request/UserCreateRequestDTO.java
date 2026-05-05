package com.infosys.vms.dto.request;

import com.infosys.vms.enums.UserRole;
import com.infosys.vms.validation.ValidPassword;
import com.infosys.vms.validation.ValidationMessages;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCreateRequestDTO {
    @NotBlank(message = ValidationMessages.NAME_REQUIRED_MSG)
    @Size(min = ValidationMessages.NAME_MIN, max = ValidationMessages.NAME_MAX,
          message = ValidationMessages.NAME_REQUIRED_MSG)
    private String name;

    @NotBlank(message = ValidationMessages.EMAIL_REQUIRED_MSG)
    @Email(message = ValidationMessages.EMAIL_MSG)
    private String email;

    @NotBlank(message = ValidationMessages.PASSWORD_REQUIRED_MSG)
    @ValidPassword
    private String password;

    @NotNull(message = ValidationMessages.ROLE_REQUIRED_MSG)
    private UserRole role;
}
