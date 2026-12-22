package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateAssessorStatusRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.AssessorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assessors")
@RequiredArgsConstructor
public class AssessorController {

    private final AssessorService assessorService;

    @GetMapping
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<AssessorResponse>>> getAllAssessors() {
        return ResponseEntity.ok(ApiResponse.ok(assessorService.getAllAssessors()));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('ASSESSOR')")
    public ResponseEntity<ApiResponse<AssessorResponse>> getMyProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(assessorService.getMyAssessorProfile(user.getId())));
    }

    @PatchMapping("/me/status")
    @PreAuthorize("hasRole('ASSESSOR')")
    public ResponseEntity<ApiResponse<AssessorResponse>> updateMyStatus(
            @Valid @RequestBody UpdateAssessorStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails user
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Assessor status updated", assessorService.updateMyStatus(user.getId(), request)));
    }
}
