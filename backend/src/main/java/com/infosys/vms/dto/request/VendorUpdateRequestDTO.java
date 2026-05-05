package com.infosys.vms.dto.request;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorUpdateRequestDTO {
    private String companyName;
    private String contactPhone;
    private String address;
    private String contactEmail;
}
