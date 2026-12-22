package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.ApprovalDecision;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ClaimApprovalResponse {
    private Long id;
    private Long claimId;
    private String claimNumber;
    private Long ruleId;
    private String ruleName;
    private Role requiredRole;
    private Integer levelOrder;
    private Long approverId;
    private String approverName;
    private ApprovalDecision decision;
    private String comments;
    private Instant decidedAt;
}
