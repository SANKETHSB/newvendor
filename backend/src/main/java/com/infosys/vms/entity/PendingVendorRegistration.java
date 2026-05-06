package com.infosys.vms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Temporary storage for vendor registration data before email verification.
 * Once email is verified, this data is used to create User and Vendor entities,
 * then this record is deleted.
 */
@Entity
@Table(name = "pending_vendor_registrations", uniqueConstraints = {
        @UniqueConstraint(columnNames = "email"),
        @UniqueConstraint(columnNames = "gst_number"),
        @UniqueConstraint(columnNames = "registration_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PendingVendorRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @NotBlank
    private String name;

    @Column(nullable = false, unique = true)
    @NotBlank
    @Email
    private String email;

    @Column(nullable = false)
    @NotBlank
    private String password; // Already encoded

    @Column(name = "company_name", nullable = false)
    @NotBlank
    private String companyName;

    @Column(name = "gst_number", nullable = false, unique = true)
    @NotBlank
    private String gstNumber;

    @Column(name = "registration_id", nullable = false, unique = true)
    @NotBlank
    private String registrationId;

    @Column(name = "contact_phone")
    private String contactPhone;

    private String address;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /** Expiry time for this pending registration (e.g., 48 hours from creation) */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
