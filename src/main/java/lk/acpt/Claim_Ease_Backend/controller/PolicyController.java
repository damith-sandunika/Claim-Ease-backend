package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.LinkPolicyRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.PolicyRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.PolicyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/policies")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> createPolicy(
            @Valid @RequestBody PolicyRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Policy created", policyService.createPolicy(request, actor.getId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> updatePolicy(
            @PathVariable Long id,
            @Valid @RequestBody PolicyRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Policy updated", policyService.updatePolicy(id, request, actor.getId())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ResponseEntity<ApiResponse<List<PolicyResponse>>> getAllPolicies() {
        return ResponseEntity.ok(ApiResponse.ok(policyService.getAllPolicies()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('POLICYHOLDER')")
    public ResponseEntity<ApiResponse<List<PolicyResponse>>> getMyPolicies(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(policyService.getMyPolicies(user.getId())));
    }

    @GetMapping("/expiring")
    public ResponseEntity<ApiResponse<List<PolicyResponse>>> getExpiringPolicies(
            @RequestParam(defaultValue = "30") int days,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok(policyService.getExpiringPolicies(user.getId(), days)));
    }

    @PostMapping("/link")
    @PreAuthorize("hasRole('POLICYHOLDER')")
    public ResponseEntity<ApiResponse<PolicyResponse>> linkPolicy(
            @Valid @RequestBody LinkPolicyRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Policy linked to your account", policyService.linkPolicy(request, user.getId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PolicyResponse>> getPolicyById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok(policyService.getPolicyById(id, user.getId())));
    }

    @PostMapping("/{id}/photos")
    @PreAuthorize("hasAnyRole('ADMIN','CLAIMS_OFFICER')")
    public ResponseEntity<ApiResponse<PolicyResponse>> uploadVehiclePhoto(
            @PathVariable Long id,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @RequestParam(value = "angle", required = false) String angle,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Baseline vehicle photo uploaded", policyService.uploadVehiclePhoto(id, file, angle, actor.getId())));
    }

    @DeleteMapping("/{id}/photos")
    @PreAuthorize("hasAnyRole('ADMIN','CLAIMS_OFFICER')")
    public ResponseEntity<ApiResponse<PolicyResponse>> removeVehiclePhoto(
            @PathVariable Long id,
            @RequestParam("url") String url,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Baseline vehicle photo removed", policyService.removeVehiclePhoto(id, url, actor.getId())));
    }
}
