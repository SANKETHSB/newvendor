package com.infosys.vms.repository;

import com.infosys.vms.entity.QuotationEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuotationEvaluationRepository extends JpaRepository<QuotationEvaluation, Long> {
    List<QuotationEvaluation> findByQuotationRfqIdOrderByTotalWeightedScoreDesc(Long rfqId);

    Optional<QuotationEvaluation> findByQuotationId(Long quotationId);
}
