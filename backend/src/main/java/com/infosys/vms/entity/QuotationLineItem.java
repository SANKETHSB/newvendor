package com.infosys.vms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "quotation_line_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotationLineItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quotation_id", nullable = false)
    private Quotation quotation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_line_item_id", nullable = false)
    private RFQLineItem rfqLineItem;

    @Column(name = "unit_price", nullable = false)
    @Positive
    private BigDecimal unitPrice;

    @Column(nullable = false)
    @Positive
    private Integer quantity;

    @Column(name = "line_total")
    private BigDecimal lineTotal;
}
