package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateClaimRequest {
    @NotNull(message = "Policy is required")
    private Long policyId;

    @NotNull(message = "Accident date & time is required")
    private LocalDateTime accidentDate;

    private Double accidentLat;
    private Double accidentLng;

    @NotBlank(message = "District is required")
    private String district;

    @NotBlank(message = "Location address is required")
    private String locationAddress;

    @NotBlank(message = "Accident description is required")
    private String description;

    private String policeReportNo;
    private String policeStation;
    private String accidentType;
    private String weatherCondition;
    private String driverName;
    private String driverLicenseNo;
    private String driverPhone;
    private Boolean vehicleDrivable;
    private Boolean injuriesReported;
    private String injuryDetails;
    private Boolean thirdPartyInvolved;
    private String thirdPartyDetails;
}
