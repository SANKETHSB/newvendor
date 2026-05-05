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
public class VendorRegistrationRequestDTO {
    @NotBlank(message = ValidationMessages.COMPANY_NAME_MSG)
    @Size(min = ValidationMessages.COMPANY_NAME_MIN, max = ValidationMessages.COMPANY_NAME_MAX,
          message = ValidationMessages.COMPANY_NAME_MSG)
    private String companyName;

    @NotBlank(message = ValidationMessages.GST_MSG)
    @Pattern(regexp = ValidationMessages.GST_PATTERN, message = ValidationMessages.GST_MSG)
    private String gstNumber;

    @NotBlank(message = ValidationMessages.REGISTRATION_ID_MSG)
    @Pattern(regexp = ValidationMessages.REGISTRATION_ID_PATTERN,
             message = ValidationMessages.REGISTRATION_ID_MSG)
    private String registrationId;

    @NotBlank(message = ValidationMessages.EMAIL_REQUIRED_MSG)
    @Email(message = ValidationMessages.EMAIL_MSG)
    private String contactEmail;

    @Pattern(regexp = "^$|" + ValidationMessages.PHONE_PATTERN, message = ValidationMessages.PHONE_MSG)
    private String contactPhone;

    @Size(max = ValidationMessages.ADDRESS_MAX, message = ValidationMessages.ADDRESS_MSG)
    private String address;

    @NotBlank(message = ValidationMessages.NAME_REQUIRED_MSG)
    @Size(min = ValidationMessages.NAME_MIN, max = ValidationMessages.NAME_MAX,
          message = ValidationMessages.NAME_REQUIRED_MSG)
    private String name;

    @NotBlank(message = ValidationMessages.PASSWORD_REQUIRED_MSG)
    @ValidPassword
    private String password;
}
