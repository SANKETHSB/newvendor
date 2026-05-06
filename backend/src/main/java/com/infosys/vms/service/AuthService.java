package com.infosys.vms.service;

import com.infosys.vms.dto.request.LoginRequestDTO;
import com.infosys.vms.dto.request.PasswordResetConfirmDTO;
import com.infosys.vms.dto.request.PasswordResetRequestDTO;
import com.infosys.vms.dto.request.RefreshTokenRequestDTO;
import com.infosys.vms.dto.response.LoginResponseDTO;
import com.infosys.vms.entity.User;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.UserRepository;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final VendorRepository vendorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuditLogService auditLogService;
    private final EmailService emailService;

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    private final Map<String, OtpEntry> otpStore = new ConcurrentHashMap<>();
    private static final long OTP_TTL_MS = 10 * 60 * 1000L;

    @Transactional
    public LoginResponseDTO login(LoginRequestDTO request, HttpServletRequest httpRequest) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    auditLogService.logAnonymous(request.getEmail(), AuditAction.LOGIN_FAILED, "User",
                            null, "User not found", getIp(httpRequest));
                    return new UnauthorizedAccessException("Invalid email or password");
                });

        if (Boolean.TRUE.equals(user.getIsLocked())) {
            throw new UnauthorizedAccessException("Account is locked. Contact admin.");
        }
        if (Boolean.FALSE.equals(user.getIsActive())) {
            throw new UnauthorizedAccessException("Account is deactivated.");
        }
        if (Boolean.FALSE.equals(user.getIsEmailVerified())) {
            throw new UnauthorizedAccessException(
                    "Please verify your email before logging in. Check your inbox for the verification link.");
        }

        // Check if vendor is approved (for VENDOR role only)
        if (user.getRole().name().equals("VENDOR")) {
            Optional<Vendor> vendorOpt = vendorRepository.findByUserId(user.getId());
            if (vendorOpt.isPresent()) {
                Vendor vendor = vendorOpt.get();
                if (vendor.getStatus().name().equals("PENDING_APPROVAL")) {
                    throw new UnauthorizedAccessException(
                            "Your vendor registration is pending admin approval. You will receive an email once approved.");
                }
                if (vendor.getStatus().name().equals("REJECTED")) {
                    throw new UnauthorizedAccessException(
                            "Your vendor registration has been rejected. Please contact admin for more information.");
                }
                if (vendor.getStatus().name().equals("NON_COMPLIANT")) {
                    throw new UnauthorizedAccessException(
                            "Your vendor account is non-compliant. Please contact admin to resolve compliance issues.");
                }
            }
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            int attempts = user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts();
            attempts++;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setIsLocked(true);
                log.warn("User {} locked after {} failed attempts", user.getEmail(), attempts);
            }
            userRepository.save(user);
            auditLogService.log(user, AuditAction.LOGIN_FAILED, "User", user.getId(), null,
                    "Failed attempts=" + attempts, getIp(httpRequest));
            throw new UnauthorizedAccessException("Invalid email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        auditLogService.log(user, AuditAction.LOGIN, "User", user.getId(), null, "Login successful", getIp(httpRequest));

        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getEmail());

        Long vendorId = vendorRepository.findByUserId(user.getId()).map(Vendor::getId).orElse(null);

        return LoginResponseDTO.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .role(user.getRole().name())
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .vendorId(vendorId)
                .build();
    }

    public LoginResponseDTO refreshToken(RefreshTokenRequestDTO request) {
        String token = request.getRefreshToken();
        try {
            String type = jwtUtil.extractTokenType(token);
            if (!"REFRESH".equals(type)) {
                throw new UnauthorizedAccessException("Invalid token type");
            }
            String email = jwtUtil.extractEmail(token);
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
            if (!jwtUtil.validateToken(token, email)) {
                throw new UnauthorizedAccessException("Invalid or expired refresh token");
            }
            String newAccess = jwtUtil.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
            String newRefresh = jwtUtil.generateRefreshToken(user.getId(), user.getEmail());
            Long vendorId = vendorRepository.findByUserId(user.getId()).map(Vendor::getId).orElse(null);
            return LoginResponseDTO.builder()
                    .token(newAccess)
                    .refreshToken(newRefresh)
                    .role(user.getRole().name())
                    .userId(user.getId())
                    .name(user.getName())
                    .email(user.getEmail())
                    .vendorId(vendorId)
                    .build();
        } catch (UnauthorizedAccessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedAccessException("Invalid refresh token");
        }
    }

    public void resetPasswordRequest(PasswordResetRequestDTO request) {
        Optional<User> userOpt = userRepository.findByEmail(request.getEmail());
        if (userOpt.isEmpty()) {
            return;
        }
        String otp = generateOtp();
        otpStore.put(request.getEmail(), new OtpEntry(otp, System.currentTimeMillis() + OTP_TTL_MS));
        emailService.sendPasswordResetEmail(request.getEmail(), otp);
        log.info("Password reset OTP for {} = {} (dev display)", request.getEmail(), otp);
    }

    @Transactional
    public void resetPasswordConfirm(PasswordResetConfirmDTO request) {
        OtpEntry entry = otpStore.get(request.getEmail());
        if (entry == null || entry.expiryMs < System.currentTimeMillis() || !entry.otp.equals(request.getOtp())) {
            throw new BusinessRuleViolationException("Invalid or expired OTP");
        }
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setFailedLoginAttempts(0);
        user.setIsLocked(false);
        userRepository.save(user);
        otpStore.remove(request.getEmail());
    }

    public void logout(HttpServletRequest request, User user) {
        if (user != null) {
            auditLogService.log(user, AuditAction.LOGOUT, "User", user.getId(), null, "Logout", getIp(request));
        }
    }

    private String generateOtp() {
        SecureRandom rand = new SecureRandom();
        int n = rand.nextInt(900000) + 100000;
        return String.valueOf(n);
    }

    private String getIp(HttpServletRequest request) {
        if (request == null) return "unknown";
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) return xf.split(",")[0].trim();
        return request.getRemoteAddr();
    }

    private static class OtpEntry {
        final String otp;
        final long expiryMs;

        OtpEntry(String otp, long expiryMs) {
            this.otp = otp;
            this.expiryMs = expiryMs;
        }
    }
}
