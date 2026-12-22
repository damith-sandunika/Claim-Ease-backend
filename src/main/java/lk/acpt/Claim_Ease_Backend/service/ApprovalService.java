package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.ApprovalDecisionRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimApprovalResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.User;

import java.math.BigDecimal;
import java.util.List;

public interface ApprovalService {
    void createApprovalStepsForClaim(Claim claim, BigDecimal recommendedAmount, User initiator);
    List<ClaimApprovalResponse> getPendingApprovalsForUser(Long userId);
    ClaimApprovalResponse decide(Long claimId, Long approvalId, ApprovalDecisionRequest request, Long approverId);
}
