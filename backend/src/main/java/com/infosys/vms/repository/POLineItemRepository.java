package com.infosys.vms.repository;

import com.infosys.vms.entity.POLineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface POLineItemRepository extends JpaRepository<POLineItem, Long> {
    List<POLineItem> findByPurchaseOrderId(Long purchaseOrderId);
}
