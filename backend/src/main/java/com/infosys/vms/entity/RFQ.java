package com.infosys.vms.entity;

import com.infosys.vms.enums.RFQStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rfqs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RFQ {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rfq_number", nullable = false, unique = true)
    private String rfqNumber;

    @Column(nullable = false)
    @NotBlank
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private LocalDateTime deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private RFQStatus status = RFQStatus.OPEN;

    @Column(name = "revision_number")
    @Builder.Default
    private Integer revisionNumber = 1;

    @Column(name = "attachment_path")
    private String attachmentPath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RFQLineItem> lineItems = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "rfq_invited_vendors",
            joinColumns = @JoinColumn(name = "rfq_id"),
            inverseJoinColumns = @JoinColumn(name = "vendor_id")
    )
    @Builder.Default
    private List<Vendor> invitedVendors = new ArrayList<>();

    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Quotation> quotations = new ArrayList<>();

    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL)
    @Builder.Default
    private List<RFQRevisionHistory> revisionHistories = new ArrayList<>();
}
