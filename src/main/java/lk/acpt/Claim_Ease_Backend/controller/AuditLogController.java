package lk.acpt.Claim_Ease_Backend.controller;

import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AuditLogResponse;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getRecentLogs() {
        return ResponseEntity.ok(ApiResponse.ok(auditLogService.getRecentLogs()));
    }

    @GetMapping("/claims/{claimId}/audit-logs")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getClaimLogs(@PathVariable Long claimId) {
        return ResponseEntity.ok(ApiResponse.ok(auditLogService.getLogsForEntity("CLAIM", claimId)));
    }
}
