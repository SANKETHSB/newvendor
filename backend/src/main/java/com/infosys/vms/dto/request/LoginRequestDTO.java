package com.infosys.vms.dto.request;

import com.infosys.vms.validation.ValidationMessages;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequestDTO {
    @NotBlank(message = ValidationMessages.EMAIL_REQUIRED_MSG)
    private String email;

    @NotBlank(message = ValidationMessages.PASSWORD_REQUIRED_MSG)
    private String password;
}
