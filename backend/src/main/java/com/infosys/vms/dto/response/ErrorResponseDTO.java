package com.infosys.vms.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {
    @Builder.Default
    private boolean success = false;
    private String error;
    private String message;
    private Map<String, String> fieldErrors;
    private int status;
    private LocalDateTime timestamp;
}
