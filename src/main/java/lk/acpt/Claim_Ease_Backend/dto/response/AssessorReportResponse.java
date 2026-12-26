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
    private String accidentType;
    private String weatherCondition;
    private Integer odometerKm;
    private Boolean vehicleDrivable;
    private String driverName;
    private String driverLicenseNo;
    private String driverLicenseStatus;
    private String driverPhone;
    private Boolean docsVerified;
    private Boolean alcoholSuspected;
    private String policeStation;
    private String policeReportNo;
    private Boolean injuriesReported;
    private String injuryDetails;
    private Boolean thirdPartyInvolved;
    private String thirdPartyDetails;
    private String damagedParts;
    private Instant submittedAt;
}
