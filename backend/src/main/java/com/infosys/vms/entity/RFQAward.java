package com.infosys.vms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "rfq_awards")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RFQAward {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_id", nullable = false, unique = true)
    private RFQ rfq;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "awarded_vendor_id", nullable = false)
    private Vendor awardedVendor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "awarded_quotation_id", nullable = false)
    private Quotation awardedQuotation;

    @Column(name = "award_reason", nullable = false, columnDefinition = "TEXT")
    @NotBlank
    private String awardReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "awarded_by", nullable = false)
    private User awardedBy;

    @CreationTimestamp
    @Column(name = "awarded_at", updatable = false)
    private LocalDateTime awardedAt;
}
