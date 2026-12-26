package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.ApprovalRuleRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.ApprovalRuleResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.ApprovalRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/approval-rules")
@RequiredArgsConstructor
public class ApprovalRuleController {

    private final ApprovalRuleService ruleService;

    @GetMapping
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<ApprovalRuleResponse>>> getAllRules() {
        return ResponseEntity.ok(ApiResponse.ok(ruleService.getAllRules()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ApprovalRuleResponse>> createRule(
            @Valid @RequestBody ApprovalRuleRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Approval rule created", ruleService.createRule(request, actor.getId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ApprovalRuleResponse>> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalRuleRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Approval rule updated", ruleService.updateRule(id, request, actor.getId())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteRule(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        ruleService.deleteRule(id, actor.getId());
        return ResponseEntity.ok(ApiResponse.ok("Approval rule deactivated", null));
    }
}
