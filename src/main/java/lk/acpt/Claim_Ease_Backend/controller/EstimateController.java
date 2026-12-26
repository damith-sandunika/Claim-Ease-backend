package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.FinalBillRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RequestEstimatesRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.SelectEstimateRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.SubmitEstimateRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.EstimateComparisonResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.FinalBillResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageEstimateResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.EstimateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EstimateController {

    private final EstimateService estimateService;

    @PostMapping("/claims/{claimId}/estimates/request")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<GarageEstimateResponse>>> requestEstimates(
            @PathVariable Long claimId,
            @Valid @RequestBody RequestEstimatesRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Estimate requests sent", estimateService.requestEstimates(claimId, request, actor.getId())));
    }

    @GetMapping("/garages/my/estimates")
    @PreAuthorize("hasRole('GARAGE')")
    public ResponseEntity<ApiResponse<List<GarageEstimateResponse>>> getMyEstimates(
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok(estimateService.getMyGarageEstimates(user.getId())));
    }

    @PostMapping("/claims/{claimId}/estimates")
    @PreAuthorize("hasRole('GARAGE')")
    public ResponseEntity<ApiResponse<GarageEstimateResponse>> submitEstimate(
            @PathVariable Long claimId,
            @Valid @RequestBody SubmitEstimateRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Estimate submitted", estimateService.submitEstimate(claimId, request, user.getId())));
    }

    @GetMapping("/claims/{claimId}/estimates/compare")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<EstimateComparisonResponse>> compareEstimates(@PathVariable Long claimId) {
        return ResponseEntity.ok(ApiResponse.ok(estimateService.compareEstimates(claimId)));
    }

    @PatchMapping("/claims/{claimId}/estimates/{estimateId}/select")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<GarageEstimateResponse>> selectEstimate(
            @PathVariable Long claimId,
            @PathVariable Long estimateId,
            @Valid @RequestBody SelectEstimateRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Estimate selected and routed for approval",
                estimateService.selectEstimateAndRouteForApproval(claimId, estimateId, request, actor.getId())
        ));
    }

    @PostMapping("/claims/{claimId}/final-bill")
    @PreAuthorize("hasRole('GARAGE')")
    public ResponseEntity<ApiResponse<FinalBillResponse>> submitFinalBill(
            @PathVariable Long claimId,
            @Valid @RequestBody FinalBillRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Final bill submitted", estimateService.submitFinalBill(claimId, request, user.getId())));
    }
}
