package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.ApprovalDecisionRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimApprovalResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.ApprovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    @GetMapping("/approvals/pending")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<ClaimApprovalResponse>>> getPendingApprovals(
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok(approvalService.getPendingApprovalsForUser(user.getId())));
    }

    @PostMapping("/claims/{claimId}/approvals/{approvalId}/decide")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ClaimApprovalResponse>> decide(
            @PathVariable Long claimId,
            @PathVariable Long approvalId,
            @Valid @RequestBody ApprovalDecisionRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Decision recorded", approvalService.decide(claimId, approvalId, request, actor.getId())));
    }
}
