package com.infosys.vms.repository;

import com.infosys.vms.entity.PurchaseOrder;
import com.infosys.vms.enums.POStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    Page<PurchaseOrder> findByStatus(POStatus status, Pageable pageable);

    List<PurchaseOrder> findByVendorId(Long vendorId);

    Page<PurchaseOrder> findByVendorId(Long vendorId, Pageable pageable);

    boolean existsByPoNumber(String poNumber);

    Optional<PurchaseOrder> findByRfqAwardId(Long rfqAwardId);

    @Query("SELECT COALESCE(SUM(po.totalAmount), 0) FROM PurchaseOrder po WHERE po.createdAt BETWEEN :from AND :to")
    BigDecimal getTotalSpend(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(po.totalAmount), 0) FROM PurchaseOrder po")
    BigDecimal getTotalSpendAllTime();
}
