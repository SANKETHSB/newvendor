package com.infosys.vms.repository;

import com.infosys.vms.entity.RFQLineItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RFQLineItemRepository extends JpaRepository<RFQLineItem, Long> {
    List<RFQLineItem> findByRfqId(Long rfqId);
}
