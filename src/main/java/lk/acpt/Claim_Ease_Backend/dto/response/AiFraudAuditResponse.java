package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AiFraudAuditResponse {
    private String mode;
    private String modelUsed;
    private Integer riskScore; // 0 to 100
    private String riskLevel; // LOW, MEDIUM, HIGH
    private List<String> redFlags;
    private String recommendedAction;
    private String formalEnglishSummary;
    private String managerBrief;
    private String pdpaComplianceNote;
    private List<String> redactedPiiFields;
}
