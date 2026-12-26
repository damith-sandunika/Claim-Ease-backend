package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.PolicyStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PolicyRequest {
    // Optional: auto-generated sequentially as POL-1, POL-2, ... if left blank
    private String policyNumber;

    private String holderName;
    private String holderNic;
    private String holderPhone;
    private String holderEmail;
    private String holderAddress;

    private Long policyholderId;

    @NotBlank(message = "Vehicle registration number is required")
    private String vehicleRegNo;

    @NotBlank(message = "Vehicle type is required")
    private String vehicleType;

    @NotBlank(message = "Vehicle make is required")
    private String vehicleMake;

    @NotBlank(message = "Vehicle model is required")
    private String vehicleModel;

    @NotNull(message = "Vehicle year is required")
    @Min(1950)
    @Max(2035)
    private Integer vehicleYear;

    private String chassisNumber;
    private String engineNumber;
    private String vehicleColor;
    private String fuelType;
    private Integer engineCapacityCc;

    @NotBlank(message = "Cover type is required")
    private String coverType;

    @NotNull(message = "Cover amount is required")
    @DecimalMin(value = "1.00", message = "Cover amount must be positive")
    private BigDecimal coverAmount;

    @DecimalMin(value = "0.00", message = "Excess amount cannot be negative")
    private BigDecimal excessAmount;

    @DecimalMin(value = "0.00", message = "Annual premium cannot be negative")
    private BigDecimal annualPremium;

    @Min(0)
    @Max(100)
    private Integer noClaimBonusPercent;

    private String specialConditions;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    private LocalDate endDate;

    private PolicyStatus status;
}
