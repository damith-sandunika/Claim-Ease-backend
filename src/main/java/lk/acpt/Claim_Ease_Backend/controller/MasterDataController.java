package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.MasterTypeRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.MasterTypeResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.MasterDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/master-data")
@RequiredArgsConstructor
public class MasterDataController {

    private final MasterDataService masterDataService;

    @GetMapping("/vehicle-types")
    public ResponseEntity<ApiResponse<List<MasterTypeResponse>>> getVehicleTypes(
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(masterDataService.getVehicleTypes(activeOnly)));
    }

    @GetMapping("/vehicle-types/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MasterTypeResponse>> getVehicleType(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(masterDataService.getVehicleTypeById(id)));
    }

    @PostMapping("/vehicle-types")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MasterTypeResponse>> createVehicleType(
            @Valid @RequestBody MasterTypeRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle type created", masterDataService.createVehicleType(request, actor.getId())));
    }

    @PutMapping("/vehicle-types/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MasterTypeResponse>> updateVehicleType(
            @PathVariable Long id,
            @Valid @RequestBody MasterTypeRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Vehicle type updated", masterDataService.updateVehicleType(id, request, actor.getId())));
    }

    @GetMapping("/cover-types")
    public ResponseEntity<ApiResponse<List<MasterTypeResponse>>> getCoverTypes(
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(masterDataService.getCoverTypes(activeOnly)));
    }

    @GetMapping("/cover-types/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MasterTypeResponse>> getCoverType(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(masterDataService.getCoverTypeById(id)));
    }

    @PostMapping("/cover-types")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MasterTypeResponse>> createCoverType(
            @Valid @RequestBody MasterTypeRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Cover type created", masterDataService.createCoverType(request, actor.getId())));
    }

    @PutMapping("/cover-types/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MasterTypeResponse>> updateCoverType(
            @PathVariable Long id,
            @Valid @RequestBody MasterTypeRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Cover type updated", masterDataService.updateCoverType(id, request, actor.getId())));
    }
}
