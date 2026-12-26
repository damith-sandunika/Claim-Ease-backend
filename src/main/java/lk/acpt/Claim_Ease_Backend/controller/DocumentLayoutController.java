package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateDocumentLayoutRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.DocumentLayoutResponse;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.DocumentLayoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DocumentLayoutController {

    private final DocumentLayoutService layoutService;

    @GetMapping("/document-layouts")
    public ResponseEntity<ApiResponse<List<DocumentLayoutResponse>>> getAllLayouts() {
        return ResponseEntity.ok(ApiResponse.ok(layoutService.getAllLayouts()));
    }

    @GetMapping("/document-layouts/{code}")
    public ResponseEntity<ApiResponse<DocumentLayoutResponse>> getByCode(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(layoutService.getByCode(code)));
    }

    @PutMapping("/admin/document-layouts/{code}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DocumentLayoutResponse>> updateLayout(
            @PathVariable String code,
            @Valid @RequestBody UpdateDocumentLayoutRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Document layout updated", layoutService.updateLayout(code, request, actor.getId())));
    }

    @PostMapping("/admin/document-layouts/{code}/reset")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DocumentLayoutResponse>> resetToDefault(
            @PathVariable String code,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Document layout reset to default", layoutService.resetToDefault(code, actor.getId())));
    }
}
