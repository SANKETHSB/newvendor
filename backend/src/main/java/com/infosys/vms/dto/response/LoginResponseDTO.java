package com.infosys.vms.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseDTO {
    private String token;
    private String refreshToken;
    private String role;
    private Long userId;
    private String name;
    private String email;
    private Long vendorId;
}
