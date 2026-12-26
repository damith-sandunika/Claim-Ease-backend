package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.ApprovalDecisionRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimApprovalResponse;
import lk.acpt.Claim_Ease_Backend.entity.ApprovalRule;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.ClaimApproval;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.*;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;
import lk.acpt.Claim_Ease_Backend.exception.ForbiddenException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.ApprovalMapper;
import lk.acpt.Claim_Ease_Backend.repository.ApprovalRuleRepository;
import lk.acpt.Claim_Ease_Backend.repository.ClaimApprovalRepository;
import lk.acpt.Claim_Ease_Backend.repository.ClaimRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.ApprovalService;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalRuleRepository ruleRepository;
    private final ClaimApprovalRepository approvalRepository;
    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;
    private final ApprovalMapper approvalMapper;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public void createApprovalStepsForClaim(Claim claim, BigDecimal recommendedAmount, User initiator) {
        approvalRepository.deleteByClaimIdAndDecision(claim.getId(), ApprovalDecision.PENDING);

        List<ApprovalRule> activeRules = ruleRepository.findByIsActiveTrueOrderByLevelOrderAsc();
        ApprovalRule matchedRule = activeRules.stream()
                .filter(r -> recommendedAmount.compareTo(r.getMinAmount()) >= 0
                        && (r.getMaxAmount() == null || recommendedAmount.compareTo(r.getMaxAmount()) <= 0))
                .findFirst()
                .orElse(activeRules.isEmpty() ? null : activeRules.get(activeRules.size() - 1));

        Role requiredRole = matchedRule != null ? matchedRule.getRequiredRole() : Role.CLAIMS_MANAGER;
        int levelOrder = matchedRule != null ? matchedRule.getLevelOrder() : 1;

        // If officer initiated and tier only requires CLAIMS_OFFICER (and claim is not flagged), auto-approve
        if (requiredRole == Role.CLAIMS_OFFICER
                && initiator.getRole() == Role.CLAIMS_OFFICER
                && claim.getSuspiciousStatus() != SuspiciousStatus.FLAGGED) {
            ClaimApproval approvedStep = ClaimApproval.builder()
                    .claim(claim)
                    .rule(matchedRule)
                    .requiredRole(requiredRole)
                    .levelOrder(levelOrder)
                    .approver(initiator)
                    .decision(ApprovalDecision.APPROVED)
                    .comments("Approved within Claims Officer threshold")
                    .decidedAt(Instant.now())
                    .build();
            approvalRepository.save(approvedStep);

            claim.setApprovedAmount(recommendedAmount);
            claim.setStatus(ClaimStatus.APPROVED);
            claimRepository.save(claim);

            auditLogService.log("CLAIM", claim.getId(), "CLAIM_APPROVED", initiator, "PENDING_APPROVAL",
                    "APPROVED | Rs. " + recommendedAmount, "Within Tier 1 threshold");

            notificationService.notifyUser(
                    claim.getPolicyholder(), claim,
                    "CLAIM_APPROVED",
                    "Claim Approved: " + claim.getClaimNumber(),
                    "Your claim has been approved for Rs. " + recommendedAmount + ". The selected garage can now proceed with repairs.",
                    NotificationType.STATUS_UPDATE, true
            );
            return;
        }

        ClaimApproval pending = ClaimApproval.builder()
                .claim(claim)
                .rule(matchedRule)
                .requiredRole(requiredRole)
                .levelOrder(levelOrder)
                .decision(ApprovalDecision.PENDING)
                .build();
        approvalRepository.save(pending);

        claim.setStatus(ClaimStatus.PENDING_APPROVAL);
        claimRepository.save(claim);

        // Notify approvers with the required role
        List<User> approvers = userRepository.findByRoleAndIsActiveTrue(requiredRole);
        for (User approver : approvers) {
            notificationService.notifyUser(
                    approver, claim,
                    "APPROVAL_REQUIRED",
                    "Approval Required: " + claim.getClaimNumber(),
                    "Claim " + claim.getClaimNumber() + " (Rs. " + recommendedAmount + ") requires your approval.",
                    NotificationType.APPROVAL_REQUIRED, true
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimApprovalResponse> getPendingApprovalsForUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return approvalRepository.findByRequiredRoleAndDecisionOrderByIdDesc(user.getRole(), ApprovalDecision.PENDING)
                .stream()
                .map(approvalMapper::toApprovalResponse)
                .toList();
    }

    @Override
    @Transactional
    public ClaimApprovalResponse decide(Long claimId, Long approvalId, ApprovalDecisionRequest request, Long approverId) {
        ClaimApproval approval = approvalRepository.findById(approvalId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval step not found"));
        if (!approval.getClaim().getId().equals(claimId)) {
            throw new ResourceNotFoundException("Approval does not belong to this claim");
        }
        if (approval.getDecision() != ApprovalDecision.PENDING) {
            throw new BusinessRuleException("This approval step has already been decided");
        }

        User approver = userRepository.findById(approverId)
                .orElseThrow(() -> new ResourceNotFoundException("Approver not found"));

        if (approver.getRole() != approval.getRequiredRole() && approver.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Your role (" + approver.getRole() + ") cannot decide a " + approval.getRequiredRole() + " approval step");
        }

        Claim claim = approval.getClaim();
        if (request.getDecision() == ApprovalDecision.APPROVED
                && claim.getSuspiciousStatus() == SuspiciousStatus.FLAGGED) {
            throw new BusinessRuleException("Cannot approve a claim while a suspicious flag is unresolved. Resolve the flag first.");
        }

        approval.setApprover(approver);
        approval.setDecision(request.getDecision());
        approval.setComments(request.getComments().trim());
        approval.setDecidedAt(Instant.now());
        ClaimApproval saved = approvalRepository.save(approval);

        String oldStatus = claim.getStatus().name();
        if (request.getDecision() == ApprovalDecision.APPROVED) {
            claim.setApprovedAmount(claim.getRecommendedAmount());
            claim.setStatus(ClaimStatus.APPROVED);
            claimRepository.save(claim);

            auditLogService.log("CLAIM", claim.getId(), "CLAIM_APPROVED", approver, oldStatus,
                    "APPROVED | Rs. " + claim.getApprovedAmount(), request.getComments());

            notificationService.notifyUser(
                    claim.getPolicyholder(), claim,
                    "CLAIM_APPROVED",
                    "Claim Approved: " + claim.getClaimNumber(),
                    "Your claim has been approved for Rs. " + claim.getApprovedAmount() + ".",
                    NotificationType.STATUS_UPDATE, true
            );
        } else if (request.getDecision() == ApprovalDecision.REJECTED) {
            claim.setStatus(ClaimStatus.REJECTED);
            claim.setRejectionReason(request.getComments().trim());
            claimRepository.save(claim);

            auditLogService.log("CLAIM", claim.getId(), "CLAIM_REJECTED", approver, oldStatus,
                    "REJECTED", request.getComments());

            notificationService.notifyUser(
                    claim.getPolicyholder(), claim,
                    "CLAIM_REJECTED",
                    "Claim Rejected: " + claim.getClaimNumber(),
                    "Your claim was rejected. Reason: " + claim.getRejectionReason(),
                    NotificationType.STATUS_UPDATE, true
            );
        } else if (request.getDecision() == ApprovalDecision.RETURNED) {
            claim.setStatus(ClaimStatus.UNDER_REVIEW);
            claimRepository.save(claim);

            auditLogService.log("CLAIM", claim.getId(), "CLAIM_RETURNED", approver, oldStatus,
                    "UNDER_REVIEW", request.getComments());

            if (claim.getAssignedOfficer() != null) {
                notificationService.notifyUser(
                        claim.getAssignedOfficer(), claim,
                        "CLAIM_RETURNED",
                        "Claim Returned for Revision: " + claim.getClaimNumber(),
                        approver.getFullName() + " returned the claim for revision: " + request.getComments(),
                        NotificationType.STATUS_UPDATE, true
                );
            }
        }

        return approvalMapper.toApprovalResponse(saved);
    }
}
