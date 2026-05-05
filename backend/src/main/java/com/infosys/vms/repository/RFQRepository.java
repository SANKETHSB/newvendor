package com.infosys.vms.repository;

import com.infosys.vms.entity.RFQ;
import com.infosys.vms.enums.RFQStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RFQRepository extends JpaRepository<RFQ, Long> {
    Page<RFQ> findByStatus(RFQStatus status, Pageable pageable);

    List<RFQ> findByStatusAndDeadlineBefore(RFQStatus status, LocalDateTime deadline);

    @Query("SELECT DISTINCT r FROM RFQ r JOIN r.invitedVendors v WHERE v.id = :vendorId")
    Page<RFQ> findByInvitedVendorId(@Param("vendorId") Long vendorId, Pageable pageable);

    @Query("SELECT DISTINCT r FROM RFQ r JOIN r.invitedVendors v WHERE v.id = :vendorId AND r.status = :status")
    List<RFQ> findByInvitedVendorIdAndStatus(@Param("vendorId") Long vendorId, @Param("status") RFQStatus status);

    Long countByStatus(RFQStatus status);

    boolean existsByRfqNumber(String rfqNumber);

    List<RFQ> findByTitleContainingIgnoreCase(String title);
}
