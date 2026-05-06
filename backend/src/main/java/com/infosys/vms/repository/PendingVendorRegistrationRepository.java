package com.infosys.vms.repository;

import com.infosys.vms.entity.PendingVendorRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PendingVendorRegistrationRepository extends JpaRepository<PendingVendorRegistration, Long> {
    
    Optional<PendingVendorRegistration> findByEmail(String email);
    
    boolean existsByEmail(String email);
    
    boolean existsByGstNumber(String gstNumber);
    
    boolean existsByRegistrationId(String registrationId);
    
    void deleteByEmail(String email);
    
    void deleteByExpiresAtBefore(LocalDateTime dateTime);
}
