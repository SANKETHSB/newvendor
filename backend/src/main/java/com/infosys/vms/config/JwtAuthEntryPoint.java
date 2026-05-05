package com.infosys.vms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infosys.vms.dto.response.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtAuthEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponseDTO error = ErrorResponseDTO.builder()
                .error("Unauthorized")
                .message("Authentication is required to access this resource")
                .status(401)
                .timestamp(LocalDateTime.now())
                .fieldErrors(Map.of())
                .build();
        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
