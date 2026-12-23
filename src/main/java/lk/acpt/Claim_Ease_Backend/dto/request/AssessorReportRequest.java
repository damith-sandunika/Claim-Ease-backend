package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.AssessmentRecommendation;
import lk.acpt.Claim_Ease_Backend.entity.enums.DamageSeverity;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AssessorReportRequest {
    @NotNull(message = "Site visit date/time is required")
    private LocalDateTime siteVisitTime;

    @NotNull(message = "Damage severity is required")
    private DamageSeverity damageSeverity;

    @NotBlank(message = "Damage description is required")
    private String damageDescription;

    @NotNull(message = "Estimated repair cost is required")
    @DecimalMin(value = "0.00", message = "Estimated repair cost cannot be negative")
    private BigDecimal estimatedRepairCost;

    @NotNull(message = "Recommendation is required")
    private AssessmentRecommendation recommendation;

    private String notes;

    // On-site verification & incident fields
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
}
