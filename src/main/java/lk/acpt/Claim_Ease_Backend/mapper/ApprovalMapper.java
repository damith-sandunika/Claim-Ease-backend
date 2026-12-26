package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.ApprovalRuleResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimApprovalResponse;
import lk.acpt.Claim_Ease_Backend.entity.ApprovalRule;
import lk.acpt.Claim_Ease_Backend.entity.ClaimApproval;
import org.springframework.stereotype.Component;

@Component
public class ApprovalMapper {

    public ApprovalRuleResponse toRuleResponse(ApprovalRule r) {
        if (r == null) return null;
        return ApprovalRuleResponse.builder()
                .id(r.getId())
                .ruleName(r.getRuleName())
                .minAmount(r.getMinAmount())
                .maxAmount(r.getMaxAmount())
                .requiredRole(r.getRequiredRole())
                .levelOrder(r.getLevelOrder())
                .isActive(r.getIsActive())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    public ClaimApprovalResponse toApprovalResponse(ClaimApproval a) {
        if (a == null) return null;
        return ClaimApprovalResponse.builder()
                .id(a.getId())
                .claimId(a.getClaim().getId())
                .claimNumber(a.getClaim().getClaimNumber())
                .ruleId(a.getRule() != null ? a.getRule().getId() : null)
                .ruleName(a.getRule() != null ? a.getRule().getRuleName() : null)
                .requiredRole(a.getRequiredRole())
                .levelOrder(a.getLevelOrder())
                .approverId(a.getApprover() != null ? a.getApprover().getId() : null)
                .approverName(a.getApprover() != null ? a.getApprover().getFullName() : null)
                .decision(a.getDecision())
                .comments(a.getComments())
                .decidedAt(a.getDecidedAt())
                .build();
    }
}
