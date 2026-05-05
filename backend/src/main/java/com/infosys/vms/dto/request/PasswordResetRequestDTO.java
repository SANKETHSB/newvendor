package com.infosys.vms.dto.request;

import com.infosys.vms.validation.ValidationMessages;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetRequestDTO {
    @NotBlank(message = ValidationMessages.EMAIL_REQUIRED_MSG)
    @Email(message = ValidationMessages.EMAIL_MSG)
    private String email;
}
