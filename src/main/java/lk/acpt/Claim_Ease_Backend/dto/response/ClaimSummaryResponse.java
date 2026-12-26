package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Data
@Builder
public class ClaimSummaryResponse {
    private Long id;
    private String claimNumber;
    private Long policyId;
    private String policyNumber;
    private String vehicleRegNo;
    private String vehicleType;
    private String vehicleImageUrl;
    private String coverType;
    private BigDecimal coverAmount;
    private Long policyholderId;
    private String policyholderName;
    private LocalDateTime accidentDate;
    private String district;
    private String locationAddress;
    private ClaimStatus status;
    private Boolean policyCheckPassed;
    private Long assignedAssessorId;
    private String assignedAssessorName;
    private BigDecimal recommendedAmount;
    private BigDecimal approvedAmount;
    private Boolean isSuspicious;
    private SuspiciousStatus suspiciousStatus;
    private Instant createdAt;
    private Instant settledAt;
}
