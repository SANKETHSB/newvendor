package com.infosys.vms.service;

import com.infosys.vms.dto.request.VendorApprovalDTO;
import com.infosys.vms.dto.request.VendorRegistrationRequestDTO;
import com.infosys.vms.dto.request.VendorUpdateRequestDTO;
import com.infosys.vms.dto.response.ApprovalHistoryEntryDTO;
import com.infosys.vms.dto.response.ApprovalTimeMetricsDTO;
import com.infosys.vms.dto.response.ComplianceDocumentResponseDTO;
import com.infosys.vms.dto.response.VendorResponseDTO;
import com.infosys.vms.dto.response.VendorSummaryDTO;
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
import com.infosys.vms.exception.UnauthorizedAccessException;
import com.infosys.vms.repository.PendingVendorRegistrationRepository;
import com.infosys.vms.repository.UserRepository;
import com.infosys.vms.repository.VendorRepository;
import com.infosys.vms.util.InputSanitizer;
import com.infosys.vms.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VendorService {

    private final VendorRepository vendorRepository;
    private final UserRepository userRepository;
    private final PendingVendorRegistrationRepository pendingVendorRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final EmailVerificationService emailVerificationService;
    private final SecurityUtil securityUtil;

    @Transactional
    public VendorResponseDTO registerVendor(VendorRegistrationRequestDTO dto) {
        // --- Sanitize free-text inputs (defense-in-depth vs XSS / script injection) ---
        String companyName   = InputSanitizer.clean(dto.getCompanyName());
        String gstNumber     = InputSanitizer.clean(dto.getGstNumber());
        String registrationId = InputSanitizer.clean(dto.getRegistrationId());
        String contactEmail  = InputSanitizer.clean(dto.getContactEmail());
        String contactPhone  = InputSanitizer.clean(dto.getContactPhone());
        String address       = InputSanitizer.clean(dto.getAddress());
        String name          = InputSanitizer.clean(dto.getName());

        // --- Duplicate detection (check both existing users/vendors AND pending registrations) ---
        if (userRepository.existsByEmail(contactEmail)) {
            throw new DuplicateResourceException("User with email already exists");
        }
        if (pendingVendorRepository.existsByEmail(contactEmail)) {
            throw new DuplicateResourceException("A registration with this email is already pending verification");
        }
        if (vendorRepository.existsByGstNumber(gstNumber)) {
            throw new DuplicateResourceException("Vendor with GST " + gstNumber + " already exists");
        }
        if (pendingVendorRepository.existsByGstNumber(gstNumber)) {
            throw new DuplicateResourceException("A registration with this GST number is already pending verification");
        }
        if (vendorRepository.existsByRegistrationId(registrationId)) {
            throw new DuplicateResourceException("Vendor with Registration ID " + registrationId + " already exists");
        }
        if (pendingVendorRepository.existsByRegistrationId(registrationId)) {
            throw new DuplicateResourceException("A registration with this Registration ID is already pending verification");
        }

        // --- Store in pending table (User and Vendor will be created AFTER email verification) ---
        PendingVendorRegistration pending = PendingVendorRegistration.builder()
                .name(name)
                .email(contactEmail)
                .password(passwordEncoder.encode(dto.getPassword()))
                .companyName(companyName)
                .gstNumber(gstNumber)
                .registrationId(registrationId)
                .contactPhone(contactPhone)
                .address(address)
                .expiresAt(java.time.LocalDateTime.now().plusHours(48)) // 48 hours to verify
                .build();
        pending = pendingVendorRepository.save(pending);

        // --- Send email verification link ---
        emailVerificationService.issue(contactEmail);

        // --- Return a response indicating verification is needed ---
        return VendorResponseDTO.builder()
                .companyName(companyName)
                .contactEmail(contactEmail)
                .status(VendorStatus.PENDING_APPROVAL)
                .build();
    }

    /**
     * Throws if the vendor is not yet {@link VendorStatus#APPROVED}. Used to gate RFQ/quotation
     * access for pending, rejected, or non-compliant vendors.
     */
    public void ensureApproved(Vendor vendor) {
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new UnauthorizedAccessException(
                    "Your vendor account is " + vendor.getStatus().name().toLowerCase().replace('_', ' ')
                            + ". You cannot access RFQs until an admin approves your registration.");
        }
    }

    public VendorResponseDTO getVendorById(Long id) {
        Vendor v = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", id));
        return toResponse(v);
    }

    public VendorResponseDTO getMyVendor(Long userId) {
        Vendor v = vendorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "userId", userId));
        return toResponse(v);
    }

    public Page<VendorResponseDTO> getAllVendors(VendorStatus status, Pageable pageable) {
        Page<Vendor> page = (status == null)
                ? vendorRepository.findAll(pageable)
                : vendorRepository.findByStatus(status, pageable);
        return page.map(this::toResponse);
    }

    public Page<VendorResponseDTO> searchVendors(String keyword, Pageable pageable) {
        return vendorRepository.searchVendors(keyword, pageable).map(this::toResponse);
    }

    public List<VendorSummaryDTO> getApprovedVendorSummaries() {
        return vendorRepository.findByStatus(VendorStatus.APPROVED).stream()
                .map(v -> VendorSummaryDTO.builder()
                        .id(v.getId())
                        .companyName(v.getCompanyName())
                        .status(v.getStatus())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public VendorResponseDTO approveVendor(Long id, VendorApprovalDTO dto) {
        Vendor v = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", id));
        // US-03 AC #8: status transition rules.
        if (v.getStatus() == VendorStatus.APPROVED) {
            throw new BusinessRuleViolationException("Vendor is already approved");
        }
        if (v.getStatus() == VendorStatus.NON_COMPLIANT) {
            throw new BusinessRuleViolationException(
                    "Cannot approve a non-compliant vendor. Resolve compliance issues first.");
        }
        VendorStatus oldStatus = v.getStatus();
        User actor = securityUtil.getCurrentUser();

        v.setStatus(VendorStatus.APPROVED);
        // US-03 AC #10: approval time metric.
        v.setApprovedAt(LocalDateTime.now());
        v.setApprovedBy(actor.getId());
        // Clear prior rejection stamps if this is a re-approval.
        v.setRejectedAt(null);
        v.setRejectedBy(null);
        v = vendorRepository.save(v);

        auditLogService.log(actor, AuditAction.APPROVE, "Vendor", v.getId(),
                oldStatus.name(), VendorStatus.APPROVED.name() + " | " + dto.getComments(), null);

        notificationService.createNotification(v.getUser().getId(),
                "Vendor Approved",
                "Your registration has been approved. Comments: " + dto.getComments(),
                NotificationType.VENDOR_APPROVAL);
        emailService.sendVendorApprovalEmail(v.getContactEmail(), v.getCompanyName(), true, dto.getComments());

        return toResponse(v);
    }

    @Transactional
    public VendorResponseDTO rejectVendor(Long id, VendorApprovalDTO dto) {
        Vendor v = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", id));
        // US-03 AC #8: prevent rejecting a vendor that is already rejected.
        if (v.getStatus() == VendorStatus.REJECTED) {
            throw new BusinessRuleViolationException("Vendor is already rejected");
        }
        VendorStatus oldStatus = v.getStatus();
        User actor = securityUtil.getCurrentUser();

        v.setStatus(VendorStatus.REJECTED);
        v.setRejectedAt(LocalDateTime.now());
        v.setRejectedBy(actor.getId());
        v = vendorRepository.save(v);

        auditLogService.log(actor, AuditAction.REJECT, "Vendor", v.getId(),
                oldStatus.name(), VendorStatus.REJECTED.name() + " | " + dto.getComments(), null);

        notificationService.createNotification(v.getUser().getId(),
                "Vendor Rejected",
                "Your registration has been rejected. Reason: " + dto.getComments(),
                NotificationType.VENDOR_APPROVAL);
        emailService.sendVendorApprovalEmail(v.getContactEmail(), v.getCompanyName(), false, dto.getComments());

        return toResponse(v);
    }

    /**
     * US-03 AC #7: expose the approval history of a vendor as an ordered list of audit entries
     * (REGISTER, APPROVE, REJECT). Pulled from the immutable audit log.
     */
    public List<ApprovalHistoryEntryDTO> getApprovalHistory(Long vendorId) {
        // Ensure the vendor exists so we don't leak non-existent IDs.
        vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", vendorId));
        java.time.LocalDateTime from = java.time.LocalDateTime.now().minusYears(20);
        java.time.LocalDateTime to = java.time.LocalDateTime.now().plusDays(1);
        return auditLogService.findForEntity("Vendor", vendorId, from, to).stream()
                .filter(log -> log.getAction() == AuditAction.APPROVE
                        || log.getAction() == AuditAction.REJECT
                        || log.getAction() == AuditAction.REGISTER)
                .map(log -> ApprovalHistoryEntryDTO.builder()
                        .timestamp(log.getTimestamp())
                        .action(log.getAction().name())
                        .actorUserId(log.getUserId())
                        .actorName(log.getUserName())
                        .fromStatus(log.getOldValue())
                        .toStatus(log.getNewValue())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * US-03 AC #10: mean and median approval latency (in hours) across all currently-approved
     * vendors. Only uses vendors that have a non-null {@code approvedAt}.
     */
    public ApprovalTimeMetricsDTO getApprovalTimeMetrics() {
        List<Vendor> approved = vendorRepository.findByStatus(VendorStatus.APPROVED);
        List<Double> hoursList = approved.stream()
                .filter(v -> v.getRegisteredAt() != null && v.getApprovedAt() != null)
                .map(v -> (double) java.time.Duration.between(v.getRegisteredAt(), v.getApprovedAt()).toMinutes() / 60.0)
                .sorted()
                .collect(Collectors.toList());
        double avg = hoursList.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double median;
        if (hoursList.isEmpty()) {
            median = 0.0;
        } else if (hoursList.size() % 2 == 1) {
            median = hoursList.get(hoursList.size() / 2);
        } else {
            median = (hoursList.get(hoursList.size() / 2 - 1) + hoursList.get(hoursList.size() / 2)) / 2.0;
        }
        return ApprovalTimeMetricsDTO.builder()
                .sampleSize(hoursList.size())
                .averageHours(Math.round(avg * 100.0) / 100.0)
                .medianHours(Math.round(median * 100.0) / 100.0)
                .build();
    }

    @Transactional
    public VendorResponseDTO updateVendorProfile(Long id, VendorUpdateRequestDTO dto) {
        Vendor v = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", id));
        User actor = securityUtil.getCurrentUser();
        if (actor.getRole() == UserRole.VENDOR && !v.getUser().getId().equals(actor.getId())) {
            throw new UnauthorizedAccessException("Cannot update another vendor's profile");
        }
        if (dto.getCompanyName() != null) v.setCompanyName(dto.getCompanyName());
        if (dto.getContactPhone() != null) v.setContactPhone(dto.getContactPhone());
        if (dto.getAddress() != null) v.setAddress(dto.getAddress());
        if (dto.getContactEmail() != null) v.setContactEmail(dto.getContactEmail());
        v = vendorRepository.save(v);
        auditLogService.log(actor, AuditAction.UPDATE, "Vendor", v.getId(), null, "Profile updated", null);
        return toResponse(v);
    }

    public Vendor findEntityById(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", id));
    }

    public VendorResponseDTO toResponse(Vendor v) {
        VendorResponseDTO dto = VendorResponseDTO.builder()
                .id(v.getId())
                .userId(v.getUser() != null ? v.getUser().getId() : null)
                .userName(v.getUser() != null ? v.getUser().getName() : null)
                .companyName(v.getCompanyName())
                .gstNumber(v.getGstNumber())
                .registrationId(v.getRegistrationId())
                .contactEmail(v.getContactEmail())
                .contactPhone(v.getContactPhone())
                .address(v.getAddress())
                .status(v.getStatus())
                .isCompliant(v.getIsCompliant())
                .performanceRating(v.getPerformanceRating())
                .registeredAt(v.getRegisteredAt())
                .build();
        if (v.getComplianceDocuments() != null) {
            dto.setComplianceDocuments(v.getComplianceDocuments().stream()
                    .map(d -> modelMapper.map(d, ComplianceDocumentResponseDTO.class))
                    .collect(Collectors.toList()));
        }
        return dto;
    }

    private void notifyAdmins(String title, String message, NotificationType type) {
        userRepository.findByRole(UserRole.ADMIN)
                .forEach(admin -> notificationService.createNotification(admin.getId(), title, message, type));
    }
}
