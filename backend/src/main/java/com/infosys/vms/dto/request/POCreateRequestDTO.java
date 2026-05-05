package com.infosys.vms.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class POCreateRequestDTO {
    @NotNull
    private Long rfqAwardId;

    @NotNull
    @Future
    private LocalDate deliveryDate;
}
