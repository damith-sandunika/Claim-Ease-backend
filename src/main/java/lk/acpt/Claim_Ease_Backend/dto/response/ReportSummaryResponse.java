package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ReportSummaryResponse {
    private long totalClaims;
    private long openClaims;
    private long paidClaims;
    private long rejectedClaims;
    private long pendingApprovals;
    private long flaggedSuspicious;
    private double averageSettlementDays;
    private BigDecimal totalAmountPaid;
    private BigDecimal pendingApprovalValue;
    private Map<String, Long> claimsByStatus;
    private List<GroupMetric> byArea;
    private List<GroupMetric> byVehicleType;

    @Data
    @Builder
    public static class GroupMetric {
        private String label;
        private long count;
        private BigDecimal totalPaid;
    }
}
