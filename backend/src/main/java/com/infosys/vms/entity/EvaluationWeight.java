package com.infosys.vms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Entity
@Table(name = "evaluation_weights")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationWeight {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_id", nullable = false, unique = true)
    private RFQ rfq;

    @Column(name = "price_weight", nullable = false)
    @Positive
    private Double priceWeight;

    @Column(name = "quality_weight", nullable = false)
    @Positive
    private Double qualityWeight;

    @Column(name = "delivery_weight", nullable = false)
    @Positive
    private Double deliveryWeight;

    @Column(name = "compliance_weight", nullable = false)
    @Positive
    private Double complianceWeight;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "configured_by")
    private User configuredBy;
}
