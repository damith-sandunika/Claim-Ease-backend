package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.FlagSuspiciousRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.ResolveSuspiciousRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationType;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lk.acpt.Claim_Ease_Backend.exception.BadRequestException;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.ClaimMapper;
import lk.acpt.Claim_Ease_Backend.repository.ClaimRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.NotificationService;
import lk.acpt.Claim_Ease_Backend.service.SuspiciousClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SuspiciousClaimServiceImpl implements SuspiciousClaimService {

    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;
    private final ClaimMapper claimMapper;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public ClaimSummaryResponse flagClaim(Long claimId, FlagSuspiciousRequest request, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        if (claim.getStatus() == ClaimStatus.PAID || claim.getStatus() == ClaimStatus.REJECTED) {
            throw new BusinessRuleException("Cannot flag a claim that is already closed");
        }

        String oldVal = claim.getSuspiciousStatus().name();
        claim.setIsSuspicious(true);
        claim.setSuspiciousStatus(SuspiciousStatus.FLAGGED);
        claim.setSuspiciousCategory(request.getCategory().trim());
        claim.setSuspiciousReason(request.getReason().trim());
        claim.setSuspiciousFlaggedBy(actor);
        claim.setSuspiciousResolvedBy(null);
        claim.setSuspiciousResolutionNotes(null);

        Claim saved = claimRepository.save(claim);

        auditLogService.log("CLAIM", saved.getId(), "FLAGGED_SUSPICIOUS", actor, oldVal,
                "FLAGGED (" + request.getCategory() + ")", request.getReason());

        List<User> managers = userRepository.findByRoleAndIsActiveTrue(Role.CLAIMS_MANAGER);
        for (User manager : managers) {
            notificationService.notifyUser(
                    manager, saved,
                    "SUSPICIOUS_FLAGGED",
                    "Suspicious Claim Flagged: " + saved.getClaimNumber(),
                    actor.getFullName() + " flagged claim " + saved.getClaimNumber()
                            + " (" + request.getCategory() + "): " + request.getReason(),
                    NotificationType.SUSPICIOUS_FLAG, true
            );
        }

        return claimMapper.toSummary(saved);
    }

    @Override
    @Transactional
    public ClaimSummaryResponse resolveFlag(Long claimId, ResolveSuspiciousRequest request, Long managerId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager not found"));

        if (claim.getSuspiciousStatus() != SuspiciousStatus.FLAGGED) {
            throw new BusinessRuleException("This claim does not have an active suspicious flag");
        }
        if (request.getResolution() != SuspiciousStatus.CLEARED
                && request.getResolution() != SuspiciousStatus.CONFIRMED_FRAUD) {
            throw new BadRequestException("Resolution must be either CLEARED or CONFIRMED_FRAUD");
        }

        claim.setSuspiciousStatus(request.getResolution());
        claim.setSuspiciousResolvedBy(manager);
        claim.setSuspiciousResolutionNotes(request.getNotes().trim());

        if (request.getResolution() == SuspiciousStatus.CLEARED) {
            claim.setIsSuspicious(false);
        } else {
            claim.setStatus(ClaimStatus.REJECTED);
            claim.setRejectionReason("Rejected following suspicious claim investigation: " + request.getNotes().trim());
            notificationService.notifyUser(
                    claim.getPolicyholder(), claim,
                    "CLAIM_REJECTED",
                    "Claim Rejected: " + claim.getClaimNumber(),
                    claim.getRejectionReason(),
                    NotificationType.STATUS_UPDATE, true
            );
        }

        Claim saved = claimRepository.save(claim);
        auditLogService.log("CLAIM", saved.getId(), "SUSPICIOUS_FLAG_RESOLVED", manager, "FLAGGED",
                request.getResolution().name(), request.getNotes());

        return claimMapper.toSummary(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimSummaryResponse> getFlaggedClaims() {
        return claimRepository.findBySuspiciousStatusOrderByCreatedAtDesc(SuspiciousStatus.FLAGGED).stream()
                .map(claimMapper::toSummary).toList();
    }
}
