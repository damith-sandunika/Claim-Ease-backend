package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.ApprovalRuleRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ApprovalRuleResponse;
import lk.acpt.Claim_Ease_Backend.entity.ApprovalRule;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.ApprovalMapper;
import lk.acpt.Claim_Ease_Backend.repository.ApprovalRuleRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.ApprovalRuleService;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApprovalRuleServiceImpl implements ApprovalRuleService {

    private final ApprovalRuleRepository ruleRepository;
    private final UserRepository userRepository;
    private final ApprovalMapper approvalMapper;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<ApprovalRuleResponse> getAllRules() {
        return ruleRepository.findAllByOrderByLevelOrderAsc().stream()
                .map(approvalMapper::toRuleResponse).toList();
    }

    @Override
    @Transactional
    public ApprovalRuleResponse createRule(ApprovalRuleRequest request, Long actorId) {
        validateAmounts(request);
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        ApprovalRule rule = ApprovalRule.builder()
                .ruleName(request.getRuleName().trim())
                .minAmount(request.getMinAmount())
                .maxAmount(request.getMaxAmount())
                .requiredRole(request.getRequiredRole())
                .levelOrder(request.getLevelOrder())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        ApprovalRule saved = ruleRepository.save(rule);
        auditLogService.log("APPROVAL_RULE", saved.getId(), "RULE_CREATED", actor, null,
                saved.getRuleName() + " -> " + saved.getRequiredRole(), "Created by Admin");

        return approvalMapper.toRuleResponse(saved);
    }

    @Override
    @Transactional
    public ApprovalRuleResponse updateRule(Long ruleId, ApprovalRuleRequest request, Long actorId) {
        validateAmounts(request);
        ApprovalRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval rule not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        String oldVal = rule.getRuleName() + " (" + rule.getRequiredRole() + ")";
        rule.setRuleName(request.getRuleName().trim());
        rule.setMinAmount(request.getMinAmount());
        rule.setMaxAmount(request.getMaxAmount());
        rule.setRequiredRole(request.getRequiredRole());
        rule.setLevelOrder(request.getLevelOrder());
        if (request.getIsActive() != null) {
            rule.setIsActive(request.getIsActive());
        }

        ApprovalRule saved = ruleRepository.save(rule);
        auditLogService.log("APPROVAL_RULE", saved.getId(), "RULE_UPDATED", actor, oldVal,
                saved.getRuleName() + " (" + saved.getRequiredRole() + ")", "Updated by Admin");

        return approvalMapper.toRuleResponse(saved);
    }

    @Override
    @Transactional
    public void deleteRule(Long ruleId, Long actorId) {
        ApprovalRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval rule not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        rule.setIsActive(false);
        ruleRepository.save(rule);
        auditLogService.log("APPROVAL_RULE", rule.getId(), "RULE_DEACTIVATED", actor, "ACTIVE", "INACTIVE", "Deactivated by Admin");
    }

    private void validateAmounts(ApprovalRuleRequest request) {
        if (request.getMaxAmount() != null && request.getMaxAmount().compareTo(request.getMinAmount()) < 0) {
            throw new BadRequestException("Maximum amount cannot be less than minimum amount");
        }
    }
}
