package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.CreateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyholderDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyholderSummaryResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.StaffDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(@RequestParam(required = false) Role role) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getAllUsers(role)));
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getStaffUsers(@RequestParam(required = false) Role role) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getStaffUsers(role)));
    }

    @GetMapping("/staff/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StaffDetailResponse>> getStaffDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getStaffDetail(id)));
    }

    @PutMapping("/staff/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateStaffUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStaffUserRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Staff user updated", userService.updateStaffUser(id, request, actor.getId())));
    }

    @GetMapping("/policyholders")
    @PreAuthorize("hasAnyRole('ADMIN','CLAIMS_MANAGER','CLAIMS_OFFICER')")
    public ResponseEntity<ApiResponse<List<PolicyholderSummaryResponse>>> getPolicyholders() {
        return ResponseEntity.ok(ApiResponse.ok(userService.getPolicyholders()));
    }

    @GetMapping("/policyholders/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CLAIMS_MANAGER','CLAIMS_OFFICER')")
    public ResponseEntity<ApiResponse<PolicyholderDetailResponse>> getPolicyholderDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getPolicyholderDetail(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> createStaffUser(
            @Valid @RequestBody CreateStaffUserRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User created successfully", userService.createStaffUser(request, actor.getId())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ResponseEntity.ok(ApiResponse.ok("User status updated", userService.updateUserStatus(id, active, actor.getId())));
    }
}
