package lk.acpt.Claim_Ease_Backend.controller;

import jakarta.validation.Valid;
import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.request.NotificationTemplateRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationLogResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationTemplateResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lk.acpt.Claim_Ease_Backend.security.CustomUserDetails;
import lk.acpt.Claim_Ease_Backend.service.NotificationTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class NotificationTemplateController {

    private final NotificationTemplateService templateService;

    @GetMapping("/admin/notification-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<NotificationTemplateResponse>>> listTemplates() {
        return ResponseEntity.ok(ApiResponse.ok(templateService.getAllTemplates()));
    }

    @GetMapping("/admin/notification-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<NotificationTemplateResponse>> getTemplate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(templateService.getTemplateById(id)));
    }

    @PutMapping("/admin/notification-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<NotificationTemplateResponse>> updateTemplate(
            @PathVariable Long id,
            @Valid @RequestBody NotificationTemplateRequest request,
            @AuthenticationPrincipal CustomUserDetails actor
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Notification template updated", templateService.updateTemplate(id, request, actor.getId())));
    }

    @GetMapping("/notification-logs")
    @PreAuthorize("hasAnyRole('ADMIN','CLAIMS_MANAGER','CLAIMS_OFFICER')")
    public ResponseEntity<ApiResponse<List<NotificationLogResponse>>> getLogs(
            @RequestParam(required = false) NotificationChannel channel
    ) {
        return ResponseEntity.ok(ApiResponse.ok(templateService.getLogs(channel)));
    }
}
