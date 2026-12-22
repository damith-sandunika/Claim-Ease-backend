package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.AssessmentRecommendation;
import lk.acpt.Claim_Ease_Backend.entity.enums.DamageSeverity;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Data
@Builder
public class AssessorReportResponse {
    private Long id;
    private Long claimId;
    private Long assessorId;
    private String assessorName;
    private LocalDateTime siteVisitTime;
    private DamageSeverity damageSeverity;
    private String damageDescription;
    private BigDecimal estimatedRepairCost;
    private AssessmentRecommendation recommendation;
    private String notes;
    private Instant submittedAt;
}
