package com.infosys.vms.repository;

import com.infosys.vms.entity.Quotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    List<Quotation> findByRfqId(Long rfqId);

    List<Quotation> findByVendorId(Long vendorId);

    Optional<Quotation> findByRfqIdAndVendorId(Long rfqId, Long vendorId);

    boolean existsByRfqIdAndVendorId(Long rfqId, Long vendorId);
}
