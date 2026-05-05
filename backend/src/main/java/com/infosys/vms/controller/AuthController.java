package com.infosys.vms.controller;

import com.infosys.vms.dto.request.LoginRequestDTO;
import com.infosys.vms.dto.request.PasswordResetConfirmDTO;
import com.infosys.vms.dto.request.PasswordResetRequestDTO;
import com.infosys.vms.dto.request.RefreshTokenRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.LoginResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.service.AuthService;
import com.infosys.vms.service.EmailVerificationService;
import com.infosys.vms.util.SecurityUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;
    private final SecurityUtil securityUtil;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> login(@Valid @RequestBody LoginRequestDTO request,
                                                               HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.success(authService.login(request, httpRequest), "Login successful"));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> refresh(@Valid @RequestBody RefreshTokenRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.success(authService.refreshToken(request), "Token refreshed"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetRequest(@Valid @RequestBody PasswordResetRequestDTO request) {
        authService.resetPasswordRequest(request);
        return ResponseEntity.ok(ApiResponse.ok("If an account exists, an OTP has been sent"));
    }

    @PostMapping("/reset-password/confirm")
    public ResponseEntity<ApiResponse<Void>> resetConfirm(@Valid @RequestBody PasswordResetConfirmDTO request) {
        authService.resetPasswordConfirm(request);
        return ResponseEntity.ok(ApiResponse.ok("Password reset successfully"));
    }

    @GetMapping("/verify-email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@RequestParam("token") String token) {
        emailVerificationService.verify(token);
        return ResponseEntity.ok(ApiResponse.ok("Email verified. Your registration is pending admin approval."));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        User user;
        try {
            user = securityUtil.getCurrentUser();
        } catch (Exception e) {
            user = null;
        }
        authService.logout(request, user);
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> me() {
        User u = securityUtil.getCurrentUser();
        LoginResponseDTO dto = LoginResponseDTO.builder()
                .userId(u.getId())
                .name(u.getName())
                .email(u.getEmail())
                .role(u.getRole().name())
                .build();
        return ResponseEntity.ok(ApiResponse.success(dto));
    }
}
