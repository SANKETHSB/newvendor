package com.infosys.vms.repository;

import com.infosys.vms.entity.RFQRevisionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RFQRevisionHistoryRepository extends JpaRepository<RFQRevisionHistory, Long> {
    List<RFQRevisionHistory> findByRfqIdOrderByChangedAtDesc(Long rfqId);
}
