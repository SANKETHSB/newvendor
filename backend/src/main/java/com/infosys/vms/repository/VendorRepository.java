package com.infosys.vms.repository;

import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.VendorStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VendorRepository extends JpaRepository<Vendor, Long> {
    Optional<Vendor> findByGstNumber(String gstNumber);

    Optional<Vendor> findByRegistrationId(String registrationId);

    Optional<Vendor> findByUserId(Long userId);

    List<Vendor> findByStatus(VendorStatus status);

    Page<Vendor> findByStatus(VendorStatus status, Pageable pageable);

    boolean existsByGstNumber(String gstNumber);

    boolean existsByRegistrationId(String registrationId);

    boolean existsByContactEmail(String email);

    @Query("SELECT v FROM Vendor v WHERE LOWER(v.companyName) LIKE LOWER(CONCAT('%',:keyword,'%')) " +
            "OR v.gstNumber LIKE %:keyword% OR v.registrationId LIKE %:keyword%")
    Page<Vendor> searchVendors(@Param("keyword") String keyword, Pageable pageable);

    Long countByStatus(VendorStatus status);
}
