package com.infosys.vms.repository;

import com.infosys.vms.entity.ComplianceDocument;
import com.infosys.vms.enums.ComplianceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ComplianceDocumentRepository extends JpaRepository<ComplianceDocument, Long> {
    List<ComplianceDocument> findByVendorId(Long vendorId);

    List<ComplianceDocument> findByExpiryDateBeforeAndComplianceStatusNot(LocalDate date, ComplianceStatus status);

    List<ComplianceDocument> findByExpiryDateBetween(LocalDate start, LocalDate end);
}
