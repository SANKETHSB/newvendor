package com.infosys.vms.service;

import com.infosys.vms.entity.PendingVendorRegistration;
import com.infosys.vms.entity.User;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.enums.NotificationType;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.enums.VendorStatus;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.DuplicateResourceException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.PendingVendorRegistrationRepository;
import com.infosys.vms.repository.UserRepository;
import com.infosys.vms.repository.VendorRepository;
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
    private final PendingVendorRegistrationRepository pendingVendorRepository;
    private final VendorRepository vendorRepository;
    private final EmailService emailService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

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

    /** 
     * Consume a token: 
     * - If pending vendor registration exists, create User and Vendor entities
     * - If user already exists, just mark email as verified
     * - Throw clear error if token is invalid or expired
     */
    @Transactional
    public void verify(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessRuleViolationException("Verification token is required.");
        }
        TokenEntry entry = tokenStore.get(token);
        if (entry == null) {
            // Token not found - check if the email was already verified
            throw new BusinessRuleViolationException("This verification link has already been used or is invalid. If you already verified your email, please wait for admin approval.");
        }
        if (entry.expiryMs < System.currentTimeMillis()) {
            tokenStore.remove(token);
            throw new BusinessRuleViolationException("Verification link has expired. Please request a new one.");
        }

        // Check if this is a pending vendor registration
        var pendingOpt = pendingVendorRepository.findByEmail(entry.email);
        if (pendingOpt.isPresent()) {
            // Complete vendor registration
            completeVendorRegistration(pendingOpt.get());
            tokenStore.remove(token);
            return;
        }

        // Otherwise, it's an existing user verification
        User user = userRepository.findByEmail(entry.email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", entry.email));
        user.setIsEmailVerified(true);
        userRepository.save(user);
        tokenStore.remove(token);
        auditLogService.log(user, AuditAction.VERIFY_EMAIL, "User", user.getId(),
                null, "Email verified", null);
    }

    /**
     * Complete vendor registration after email verification.
     * Creates User and Vendor entities from pending registration data.
     */
    private void completeVendorRegistration(PendingVendorRegistration pending) {
        // Double-check for duplicates (in case someone registered twice before verifying)
        if (userRepository.existsByEmail(pending.getEmail())) {
            pendingVendorRepository.delete(pending);
            throw new DuplicateResourceException("User with email already exists");
        }
        if (vendorRepository.existsByGstNumber(pending.getGstNumber())) {
            pendingVendorRepository.delete(pending);
            throw new DuplicateResourceException("Vendor with GST " + pending.getGstNumber() + " already exists");
        }
        if (vendorRepository.existsByRegistrationId(pending.getRegistrationId())) {
            pendingVendorRepository.delete(pending);
            throw new DuplicateResourceException("Vendor with Registration ID " + pending.getRegistrationId() + " already exists");
        }

        // Create User entity
        User user = User.builder()
                .name(pending.getName())
                .email(pending.getEmail())
                .password(pending.getPassword()) // Already encoded
                .role(UserRole.VENDOR)
                .isActive(true)
                .isLocked(false)
                .failedLoginAttempts(0)
                .isEmailVerified(true) // Email is now verified
                .build();
        user = userRepository.save(user);

        // Create Vendor entity
        Vendor vendor = Vendor.builder()
                .user(user)
                .companyName(pending.getCompanyName())
                .gstNumber(pending.getGstNumber())
                .registrationId(pending.getRegistrationId())
                .contactEmail(pending.getEmail())
                .contactPhone(pending.getContactPhone())
                .address(pending.getAddress())
                .status(VendorStatus.PENDING_APPROVAL)
                .isCompliant(true)
                .build();
        vendor = vendorRepository.save(vendor);

        // Audit trail
        auditLogService.logAnonymous(pending.getEmail(), AuditAction.REGISTER, "Vendor", vendor.getId(),
                "Registered: " + pending.getCompanyName() + " (email verified)", null);

        // Notify admins
        notifyAdmins("New Vendor Registration",
                "Vendor " + vendor.getCompanyName() + " has completed registration and is pending approval.",
                NotificationType.VENDOR_APPROVAL);

        // Delete pending registration
        pendingVendorRepository.delete(pending);
        
        log.info("Completed vendor registration for {} after email verification", pending.getEmail());
    }

    private void notifyAdmins(String title, String message, NotificationType type) {
        userRepository.findByRole(UserRole.ADMIN)
                .forEach(admin -> notificationService.createNotification(admin.getId(), title, message, type));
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
