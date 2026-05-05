package com.infosys.vms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "quotation_evaluations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotationEvaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quotation_id", nullable = false)
    private Quotation quotation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluated_by", nullable = false)
    private User evaluatedBy;

    @Column(name = "price_score")
    @PositiveOrZero
    private Double priceScore;

    @Column(name = "quality_score")
    @PositiveOrZero
    private Double qualityScore;

    @Column(name = "delivery_score")
    @PositiveOrZero
    private Double deliveryScore;

    @Column(name = "compliance_score")
    @PositiveOrZero
    private Double complianceScore;

    @Column(name = "total_weighted_score")
    private Double totalWeightedScore;

    @Column(columnDefinition = "TEXT", nullable = false)
    @NotBlank
    private String comments;

    @Column(name = "rank_position")
    private Integer rank;

    @CreationTimestamp
    @Column(name = "evaluated_at", updatable = false)
    private LocalDateTime evaluatedAt;
}
