package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.FlagSuspiciousRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.ResolveSuspiciousRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.SuspiciousClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SuspiciousClaimController {

    private final SuspiciousClaimService suspiciousService;

    @GetMapping("/claims/suspicious")
    @PreAuthorize("hasAnyRole('CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<ClaimSummaryResponse>>> getFlaggedClaims() {
        return ResponseEntity.ok(ApiResponse.ok(suspiciousService.getFlaggedClaims()));
    }

    @PostMapping("/claims/{claimId}/suspicious/flag")
    @PreAuthorize("hasAnyRole('ASSESSOR','CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ResponseEntity<ApiResponse<ClaimSummaryResponse>> flagClaim(
            @PathVariable Long claimId,
            @Valid @RequestBody FlagSuspiciousRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Claim flagged as suspicious", suspiciousService.flagClaim(claimId, request, actor.getId())));
    }

    @PostMapping("/claims/{claimId}/suspicious/resolve")
    @PreAuthorize("hasAnyRole('CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ClaimSummaryResponse>> resolveFlag(
            @PathVariable Long claimId,
            @Valid @RequestBody ResolveSuspiciousRequest request,
            @AuthenticationPrincipal CustomUserDetails manager
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Suspicious flag resolved", suspiciousService.resolveFlag(claimId, request, manager.getId())));
    }
}
