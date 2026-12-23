package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.PolicyStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
public class PolicyResponse {
    private Long id;
    private String policyNumber;
    private Long policyholderId;
    private String holderName;
    private String holderNic;
    private String vehicleRegNo;
    private String vehicleType;
    private String vehicleMake;
    private String vehicleModel;
    private Integer vehicleYear;
    private String coverType;
    private BigDecimal coverAmount;
    private BigDecimal excessAmount;
    private LocalDate startDate;
    private LocalDate endDate;
    private PolicyStatus status;
    private Instant createdAt;
}
