package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.CreateGarageRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateGarageRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.GarageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/garages")
@RequiredArgsConstructor
public class GarageController {

    private final GarageService garageService;

    @GetMapping
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<GarageResponse>>> getAllGarages(
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Boolean approvedOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(garageService.getAllGarages(district, approvedOnly)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<GarageDetailResponse>> getGarageDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(garageService.getGarageDetail(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GarageResponse>> createGarage(
            @Valid @RequestBody CreateGarageRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Garage registered", garageService.createGarage(request, actor.getId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GarageResponse>> updateGarage(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGarageRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Garage updated", garageService.updateGarage(id, request, actor.getId())));
    }

    @PatchMapping("/{id}/approval")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GarageResponse>> updateApproval(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        boolean approved = Boolean.TRUE.equals(body.get("approved"));
        return ResponseEntity.ok(ApiResponse.ok("Garage approval updated", garageService.updateApproval(id, approved, actor.getId())));
    }
}
