package com.infosys.vms.service;

import com.infosys.vms.entity.User;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages one-time email verification tokens issued at registration.
 *
 * Tokens are stored in memory (fine for single-node dev). In production this would be a
 * short-lived Redis entry or a dedicated table.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailVerificationService {

    private static final long TOKEN_TTL_MS = 24L * 60 * 60 * 1000; // 24 hours

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final AuditLogService auditLogService;

    @Value("${app.verify.base-url:http://localhost:5173}")
    private String verifyBaseUrl;

    private final Map<String, TokenEntry> tokenStore = new ConcurrentHashMap<>();

    /** Issue a token for {@code email}, store it, and send the verification link. */
    public void issue(String email) {
        String token = newToken();
        tokenStore.put(token, new TokenEntry(email, System.currentTimeMillis() + TOKEN_TTL_MS));
        String url = verifyBaseUrl + "/verify-email?token=" + token;
        emailService.sendEmailVerificationLink(email, url);
        log.info("Issued email verification token for {} (dev link: {})", email, url);
    }

    /** Consume a token: mark the matching user verified, or throw a clear error. */
    @Transactional
    public void verify(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessRuleViolationException("Verification token is required.");
        }
        TokenEntry entry = tokenStore.get(token);
        if (entry == null) {
            throw new BusinessRuleViolationException("Invalid or already-used verification link.");
        }
        if (entry.expiryMs < System.currentTimeMillis()) {
            tokenStore.remove(token);
            throw new BusinessRuleViolationException("Verification link has expired. Please request a new one.");
        }
        User user = userRepository.findByEmail(entry.email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", entry.email));
        user.setIsEmailVerified(true);
        userRepository.save(user);
        tokenStore.remove(token);
        auditLogService.log(user, AuditAction.VERIFY_EMAIL, "User", user.getId(),
                null, "Email verified", null);
    }

    private String newToken() {
        byte[] buf = new byte[32];
        new SecureRandom().nextBytes(buf);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buf);
    }

    private static final class TokenEntry {
        final String email;
        final long expiryMs;
        TokenEntry(String email, long expiryMs) { this.email = email; this.expiryMs = expiryMs; }
    }
}
