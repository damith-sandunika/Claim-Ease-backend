package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.FlagSuspiciousRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.ResolveSuspiciousRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;

import java.util.List;

public interface SuspiciousClaimService {
    ClaimSummaryResponse flagClaim(Long claimId, FlagSuspiciousRequest request, Long actorId);
    ClaimSummaryResponse resolveFlag(Long claimId, ResolveSuspiciousRequest request, Long managerId);
    List<ClaimSummaryResponse> getFlaggedClaims();
}
