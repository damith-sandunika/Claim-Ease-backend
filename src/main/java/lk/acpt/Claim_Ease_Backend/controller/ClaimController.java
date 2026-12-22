package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.AssessorReportRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.AssignAssessorRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.CreateClaimRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateClaimStatusRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorReportResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimDocumentResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.DocumentCategory;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.ClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    @PostMapping
    @PreAuthorize("hasRole('POLICYHOLDER')")
    public ResponseEntity<ApiResponse<ClaimDetailResponse>> createClaim(
            @Valid @RequestBody CreateClaimRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Accident claim submitted successfully", claimService.createClaim(request, user.getId())));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClaimSummaryResponse>>> listClaims(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Boolean suspiciousOnly,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.listClaimsForUser(user.getId(), status, district, suspiciousOnly)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClaimDetailResponse>> getClaimDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.getClaimDetail(id, user.getId())));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ClaimDocumentResponse>> uploadDocument(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam("category") DocumentCategory category,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded", claimService.uploadDocument(id, file, category, user.getId())));
    }

    @PatchMapping("/{id}/assign-assessor")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ClaimDetailResponse>> assignAssessor(
            @PathVariable Long id,
            @Valid @RequestBody AssignAssessorRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Assessor assigned", claimService.assignAssessor(id, request, user.getId())));
    }

    @PostMapping("/{id}/assessment")
    @PreAuthorize("hasRole('ASSESSOR')")
    public ResponseEntity<ApiResponse<AssessorReportResponse>> submitAssessment(
            @PathVariable Long id,
            @Valid @RequestBody AssessorReportRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Assessment report submitted", claimService.submitAssessorReport(id, request, user.getId())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ClaimDetailResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateClaimStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Claim status updated", claimService.updateClaimStatus(id, request, user.getId())));
    }
}
