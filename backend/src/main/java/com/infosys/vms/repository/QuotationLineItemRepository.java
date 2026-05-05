package com.infosys.vms.repository;

import com.infosys.vms.entity.QuotationLineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuotationLineItemRepository extends JpaRepository<QuotationLineItem, Long> {
    List<QuotationLineItem> findByQuotationId(Long quotationId);
}
