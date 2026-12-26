package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.response.ReportSummaryResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.Payment;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lk.acpt.Claim_Ease_Backend.repository.ClaimRepository;
import lk.acpt.Claim_Ease_Backend.repository.PaymentRepository;
import lk.acpt.Claim_Ease_Backend.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");

    private final ClaimRepository claimRepository;
    private final PaymentRepository paymentRepository;

    private Map<Long, BigDecimal> loadPaymentsForClaims(List<Claim> claims) {
        if (claims == null || claims.isEmpty()) return Map.of();
        List<Long> ids = claims.stream().map(Claim::getId).toList();
        return paymentRepository.findByClaimIdIn(ids).stream()
                .collect(Collectors.toMap(p -> p.getClaim().getId(), Payment::getAmount, (a, b) -> a));
    }

    @Override
    @Transactional(readOnly = true)
    public ReportSummaryResponse getSummary(LocalDate fromDate, LocalDate toDate, String district, String vehicleType) {
        List<Claim> claims = filterClaims(fromDate, toDate, district, vehicleType);
        Map<Long, BigDecimal> paidByClaimId = loadPaymentsForClaims(claims);

        long paidCount = claims.stream().filter(c -> c.getStatus() == ClaimStatus.PAID).count();
        long rejectedCount = claims.stream().filter(c -> c.getStatus() == ClaimStatus.REJECTED).count();
        long pendingApprovalCount = claims.stream().filter(c -> c.getStatus() == ClaimStatus.PENDING_APPROVAL).count();
        long flaggedCount = claims.stream().filter(c -> c.getSuspiciousStatus() == SuspiciousStatus.FLAGGED).count();
        long openCount = claims.size() - paidCount - rejectedCount;

        BigDecimal totalPaid = claims.stream()
                .map(c -> paidByClaimId.getOrDefault(c.getId(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingVal = claims.stream()
                .filter(c -> c.getStatus() == ClaimStatus.PENDING_APPROVAL && c.getRecommendedAmount() != null)
                .map(Claim::getRecommendedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double avgDays = claims.stream()
                .filter(c -> c.getStatus() == ClaimStatus.PAID && c.getSettledAt() != null && c.getCreatedAt() != null)
                .mapToDouble(c -> Duration.between(c.getCreatedAt(), c.getSettledAt()).toHours() / 24.0)
                .average()
                .orElse(0.0);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ClaimStatus st : ClaimStatus.values()) {
            long cnt = claims.stream().filter(c -> c.getStatus() == st).count();
            if (cnt > 0) byStatus.put(st.name(), cnt);
        }

        List<ReportSummaryResponse.GroupMetric> byArea = claims.stream()
                .collect(Collectors.groupingBy(Claim::getDistrict))
                .entrySet().stream()
                .map(e -> ReportSummaryResponse.GroupMetric.builder()
                        .label(e.getKey())
                        .count(e.getValue().size())
                        .totalPaid(e.getValue().stream()
                                .map(c -> paidByClaimId.getOrDefault(c.getId(), BigDecimal.ZERO))
                                .reduce(BigDecimal.ZERO, BigDecimal::add))
                        .build())
                .sorted(Comparator.comparingLong(ReportSummaryResponse.GroupMetric::getCount).reversed())
                .toList();

        List<ReportSummaryResponse.GroupMetric> byVehicle = claims.stream()
                .collect(Collectors.groupingBy(c -> c.getPolicy().getVehicleType()))
                .entrySet().stream()
                .map(e -> ReportSummaryResponse.GroupMetric.builder()
                        .label(e.getKey())
                        .count(e.getValue().size())
                        .totalPaid(e.getValue().stream()
                                .map(c -> paidByClaimId.getOrDefault(c.getId(), BigDecimal.ZERO))
                                .reduce(BigDecimal.ZERO, BigDecimal::add))
                        .build())
                .sorted(Comparator.comparingLong(ReportSummaryResponse.GroupMetric::getCount).reversed())
                .toList();

        return ReportSummaryResponse.builder()
                .totalClaims(claims.size())
                .openClaims(openCount)
                .paidClaims(paidCount)
                .rejectedClaims(rejectedCount)
                .pendingApprovals(pendingApprovalCount)
                .flaggedSuspicious(flaggedCount)
                .averageSettlementDays(Math.round(avgDays * 100.0) / 100.0)
                .totalAmountPaid(totalPaid)
                .pendingApprovalValue(pendingVal)
                .claimsByStatus(byStatus)
                .byArea(byArea)
                .byVehicleType(byVehicle)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportCsv(LocalDate fromDate, LocalDate toDate, String district, String vehicleType) {
        List<Claim> claims = filterClaims(fromDate, toDate, district, vehicleType);
        Map<Long, BigDecimal> paidByClaimId = loadPaymentsForClaims(claims);

        StringBuilder sb = new StringBuilder();
        sb.append("Claim Number,Policy Number,Vehicle Reg,Vehicle Type,District,Status,Suspicious,Approved Amount (Rs.),Paid Amount (Rs.),Created At\n");
        for (Claim c : claims) {
            BigDecimal paid = paidByClaimId.getOrDefault(c.getId(), BigDecimal.ZERO);
            sb.append(escape(c.getClaimNumber())).append(',')
                    .append(escape(c.getPolicy().getPolicyNumber())).append(',')
                    .append(escape(c.getPolicy().getVehicleRegNo())).append(',')
                    .append(c.getPolicy().getVehicleType()).append(',')
                    .append(escape(c.getDistrict())).append(',')
                    .append(c.getStatus()).append(',')
                    .append(c.getSuspiciousStatus()).append(',')
                    .append(c.getApprovedAmount() != null ? c.getApprovedAmount() : BigDecimal.ZERO).append(',')
                    .append(paid).append(',')
                    .append(c.getCreatedAt()).append('\n');
        }
        return sb.toString();
    }

    private List<Claim> filterClaims(LocalDate fromDate, LocalDate toDate, String district, String vehicleType) {
        return claimRepository.findAllWithPolicyOrderByCreatedAtDesc().stream()
                .filter(c -> {
                    LocalDate created = c.getCreatedAt().atZone(COLOMBO).toLocalDate();
                    if (fromDate != null && created.isBefore(fromDate)) return false;
                    if (toDate != null && created.isAfter(toDate)) return false;
                    return true;
                })
                .filter(c -> district == null || district.isBlank() || district.equalsIgnoreCase(c.getDistrict()))
                .filter(c -> vehicleType == null || vehicleType.isBlank()
                        || vehicleType.equalsIgnoreCase(c.getPolicy().getVehicleType()))
                .toList();
    }

    private String escape(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
