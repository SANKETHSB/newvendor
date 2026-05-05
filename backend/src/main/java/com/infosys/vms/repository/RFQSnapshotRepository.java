package com.infosys.vms.repository;

import com.infosys.vms.entity.RFQSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RFQSnapshotRepository extends JpaRepository<RFQSnapshot, Long> {
    List<RFQSnapshot> findByRfqIdOrderByRevisionNumberDesc(Long rfqId);
    
    Optional<RFQSnapshot> findByRfqIdAndRevisionNumber(Long rfqId, Integer revisionNumber);
}
