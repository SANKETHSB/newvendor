package com.infosys.vms.dto.request;

import com.infosys.vms.validation.ValidPassword;
import com.infosys.vms.validation.ValidationMessages;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetConfirmDTO {
    @NotBlank(message = ValidationMessages.EMAIL_REQUIRED_MSG)
    @Email(message = ValidationMessages.EMAIL_MSG)
    private String email;

    @NotBlank(message = ValidationMessages.OTP_REQUIRED_MSG)
    @Size(min = ValidationMessages.OTP_LENGTH, max = ValidationMessages.OTP_LENGTH,
          message = ValidationMessages.OTP_LENGTH_MSG)
    private String otp;

    @NotBlank(message = ValidationMessages.PASSWORD_REQUIRED_MSG)
    @ValidPassword
    private String newPassword;
}
