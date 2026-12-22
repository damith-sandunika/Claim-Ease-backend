package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.ApprovalRuleRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ApprovalRuleResponse;

import java.util.List;

public interface ApprovalRuleService {
    List<ApprovalRuleResponse> getAllRules();
    ApprovalRuleResponse createRule(ApprovalRuleRequest request, Long actorId);
    ApprovalRuleResponse updateRule(Long ruleId, ApprovalRuleRequest request, Long actorId);
    void deleteRule(Long ruleId, Long actorId);
}
