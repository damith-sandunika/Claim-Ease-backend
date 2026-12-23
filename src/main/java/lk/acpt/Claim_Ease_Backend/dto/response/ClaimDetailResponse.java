package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ClaimDetailResponse {
    private Long id;
    private String claimNumber;
    private PolicyResponse policy;
    private UserResponse policyholder;
    private LocalDateTime accidentDate;
    private Double accidentLat;
    private Double accidentLng;
    private String district;
    private String locationAddress;
    private String description;
    private String policeReportNo;
    private ClaimStatus status;
    private Boolean policyCheckPassed;
    private String policyCheckNotes;
    private AssessorResponse assignedAssessor;
    private Long selectedEstimateId;
    private BigDecimal recommendedAmount;
    private BigDecimal approvedAmount;
    private String rejectionReason;
    private Boolean isSuspicious;
    private SuspiciousStatus suspiciousStatus;
    private String suspiciousCategory;
    private String suspiciousReason;
    private String suspiciousFlaggedByName;
    private String suspiciousResolvedByName;
    private String suspiciousResolutionNotes;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant settledAt;

    private List<ClaimDocumentResponse> documents;
    private AssessorReportResponse assessorReport;
    private List<GarageEstimateResponse> estimates;
    private FinalBillResponse finalBill;
    private List<ClaimApprovalResponse> approvals;
    private PaymentResponse payment;
    private List<AuditLogResponse> auditTrail;
    private List<String> automatedFraudAlerts;
    private List<ClaimSummaryResponse> vehicleClaimHistory;
}
