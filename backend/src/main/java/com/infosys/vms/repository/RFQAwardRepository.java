package com.infosys.vms.repository;

import com.infosys.vms.entity.RFQAward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RFQAwardRepository extends JpaRepository<RFQAward, Long> {
    Optional<RFQAward> findByRfqId(Long rfqId);

    boolean existsByRfqId(Long rfqId);

    List<RFQAward> findByAwardedVendorId(Long vendorId);
}
