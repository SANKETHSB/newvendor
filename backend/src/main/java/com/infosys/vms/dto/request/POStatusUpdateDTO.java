package com.infosys.vms.dto.request;

import com.infosys.vms.enums.POStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class POStatusUpdateDTO {
    @NotNull
    private POStatus status;
}
