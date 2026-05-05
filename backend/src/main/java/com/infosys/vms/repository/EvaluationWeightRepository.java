package com.infosys.vms.repository;

import com.infosys.vms.entity.EvaluationWeight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvaluationWeightRepository extends JpaRepository<EvaluationWeight, Long> {
    Optional<EvaluationWeight> findByRfqId(Long rfqId);
}
