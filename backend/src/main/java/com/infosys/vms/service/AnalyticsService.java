package com.infosys.vms.service;

import com.infosys.vms.dto.response.ProcurementDashboardDTO;
import com.infosys.vms.dto.response.VendorAnalyticsResponseDTO;
import com.infosys.vms.entity.PurchaseOrder;
import com.infosys.vms.entity.Quotation;
import com.infosys.vms.entity.RFQ;
import com.infosys.vms.entity.RFQAward;
import com.infosys.vms.entity.Vendor;
import com.infosys.vms.enums.RFQStatus;
import com.infosys.vms.enums.VendorStatus;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final VendorRepository vendorRepository;
    private final RFQRepository rfqRepository;
    private final QuotationRepository quotationRepository;
    private final RFQAwardRepository rfqAwardRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final NotificationRepository notificationRepository;

    public ProcurementDashboardDTO getDashboard(Long currentUserId) {
        long totalVendors = vendorRepository.count();
        long pending = vendorRepository.countByStatus(VendorStatus.PENDING_APPROVAL);
        long approved = vendorRepository.countByStatus(VendorStatus.APPROVED);
        long open = rfqRepository.countByStatus(RFQStatus.OPEN);
        long closed = rfqRepository.countByStatus(RFQStatus.CLOSED);
        long awarded = rfqRepository.countByStatus(RFQStatus.AWARDED);
        long totalPOs = purchaseOrderRepository.count();
        BigDecimal totalSpend = purchaseOrderRepository.getTotalSpendAllTime();
        if (totalSpend == null) totalSpend = BigDecimal.ZERO;

        List<RFQ> awardedRFQs = rfqRepository.findAll().stream()
                .filter(r -> r.getStatus() == RFQStatus.AWARDED && r.getClosedAt() != null)
                .collect(Collectors.toList());
        double avgCycle = 0;
        if (!awardedRFQs.isEmpty()) {
            long totalDays = 0;
            for (RFQ r : awardedRFQs) {
                totalDays += Duration.between(r.getCreatedAt(), r.getClosedAt()).toDays();
            }
            avgCycle = totalDays * 1.0 / awardedRFQs.size();
        }

        long unreadNotifs = currentUserId == null ? 0
                : notificationRepository.countByUserIdAndIsRead(currentUserId, false);

        return ProcurementDashboardDTO.builder()
                .totalVendors(totalVendors)
                .pendingApprovals(pending)
                .approvedVendors(approved)
                .openRFQs(open)
                .closedRFQs(closed)
                .awardedRFQs(awarded)
                .totalPOs(totalPOs)
                .totalSpend(totalSpend)
                .averageRFQCycleTimeDays(avgCycle)
                .unreadNotifications(unreadNotifs)
                .build();
    }

    public VendorAnalyticsResponseDTO getVendorAnalytics(Long vendorId) {
        Vendor v = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", "id", vendorId));
        List<Quotation> quotations = quotationRepository.findByVendorId(vendorId);
        List<RFQAward> awards = rfqAwardRepository.findByAwardedVendorId(vendorId);
        int totalParticipated = quotations.size();
        int totalWon = awards.size();
        double winRatio = totalParticipated == 0 ? 0.0 : (totalWon * 1.0 / totalParticipated);
        BigDecimal avgBid = quotations.stream()
                .map(Quotation::getTotalPrice)
                .filter(p -> p != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalParticipated > 0) {
            avgBid = avgBid.divide(BigDecimal.valueOf(totalParticipated), 2, RoundingMode.HALF_UP);
        }
        double onTimeRate = computeOnTimeRate(vendorId);

        return VendorAnalyticsResponseDTO.builder()
                .vendorId(v.getId())
                .companyName(v.getCompanyName())
                .totalRFQsParticipated(totalParticipated)
                .totalRFQsWon(totalWon)
                .winRatio(round(winRatio))
                .averageBidAmount(avgBid)
                .onTimeFulfillmentRate(round(onTimeRate))
                .performanceRating(v.getPerformanceRating())
                .build();
    }

    public BigDecimal getSpendAnalytics(LocalDate from, LocalDate to) {
        LocalDateTime fromDt = (from == null ? LocalDate.now().minusYears(1) : from).atStartOfDay();
        LocalDateTime toDt = (to == null ? LocalDate.now() : to).atTime(23, 59, 59);
        BigDecimal total = purchaseOrderRepository.getTotalSpend(fromDt, toDt);
        return total == null ? BigDecimal.ZERO : total;
    }

    public Page<VendorAnalyticsResponseDTO> getVendorRankings(Pageable pageable) {
        List<VendorAnalyticsResponseDTO> all = vendorRepository.findAll().stream()
                .map(v -> getVendorAnalytics(v.getId()))
                .sorted(Comparator.comparing(VendorAnalyticsResponseDTO::getWinRatio,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
        int start = (int) Math.min(pageable.getOffset(), all.size());
        int end = Math.min(start + pageable.getPageSize(), all.size());
        List<VendorAnalyticsResponseDTO> slice = all.subList(start, end);
        return new org.springframework.data.domain.PageImpl<>(slice, pageable, all.size());
    }

    private double computeOnTimeRate(Long vendorId) {
        List<PurchaseOrder> pos = purchaseOrderRepository.findByVendorId(vendorId);
        if (pos.isEmpty()) return 0.0;
        long onTime = pos.stream()
                .filter(po -> po.getStatus() != null && (po.getStatus().name().equals("RECEIVED")
                        || po.getStatus().name().equals("CLOSED")))
                .filter(po -> po.getDeliveryDate() != null && !po.getDeliveryDate().isBefore(LocalDate.now()))
                .count();
        return onTime * 1.0 / pos.size();
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
