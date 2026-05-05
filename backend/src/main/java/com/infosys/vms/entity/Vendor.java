package com.infosys.vms.entity;

import com.infosys.vms.enums.VendorStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "vendors", uniqueConstraints = {
        @UniqueConstraint(columnNames = "gst_number"),
        @UniqueConstraint(columnNames = "registration_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vendor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "company_name", nullable = false)
    @NotBlank
    private String companyName;

    @Column(name = "gst_number", nullable = false, unique = true)
    @NotBlank
    private String gstNumber;

    @Column(name = "registration_id", nullable = false, unique = true)
    @NotBlank
    private String registrationId;

    @Column(name = "contact_email", nullable = false)
    @NotBlank
    @Email
    private String contactEmail;

    @Column(name = "contact_phone")
    private String contactPhone;

    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private VendorStatus status = VendorStatus.PENDING_APPROVAL;

    @Column(name = "is_compliant")
    @Builder.Default
    private Boolean isCompliant = true;

    @Column(name = "performance_rating")
    private Double performanceRating;

    @CreationTimestamp
    @Column(name = "registered_at", updatable = false)
    private LocalDateTime registeredAt;

    /** When an admin approved this vendor. Null until approved. Used for approval-time metrics. */
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    /** userId of the admin who approved. Null until approved. */
    @Column(name = "approved_by")
    private Long approvedBy;

    /** When an admin rejected this vendor. Null unless currently rejected. */
    @Column(name = "rejected_at")
    private LocalDateTime rejectedAt;

    /** userId of the admin who rejected. Null unless currently rejected. */
    @Column(name = "rejected_by")
    private Long rejectedBy;

    @OneToMany(mappedBy = "vendor", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ComplianceDocument> complianceDocuments = new ArrayList<>();
}
