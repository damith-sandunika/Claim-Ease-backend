package lk.acpt.Claim_Ease_Backend.controller;

import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiDamageAnalysisResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiFraudAuditResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AiQuoteAuditResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.AiClaimAssistantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiAssistantController {

    private final AiClaimAssistantService aiService;

    @PostMapping("/claims/{claimId}/damage-analysis")
    @PreAuthorize("hasAnyRole('ASSESSOR','CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<AiDamageAnalysisResponse>> analyzeDamage(
            @PathVariable Long claimId,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "PDPA-safe AI damage analysis completed",
                aiService.analyzeDamage(claimId, actor.getId())
        ));
    }

    @PostMapping("/claims/{claimId}/fraud-audit")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<AiFraudAuditResponse>> auditFraud(
            @PathVariable Long claimId,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "PDPA-safe AI fraud & decision brief completed",
                aiService.auditFraudAndBrief(claimId, actor.getId())
        ));
    }

    @PostMapping("/claims/{claimId}/quote-audit")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<AiQuoteAuditResponse>> auditQuotes(
            @PathVariable Long claimId,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "PDPA-safe AI garage quote audit completed",
                aiService.auditGarageQuotes(claimId, actor.getId())
        ));
    }
}
