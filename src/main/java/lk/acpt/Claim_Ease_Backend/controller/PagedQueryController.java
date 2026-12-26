package lk.acpt.Claim_Ease_Backend.controller;

import lk.acpt.Claim_Ease_Backend.dto.common.ApiResponse;
import lk.acpt.Claim_Ease_Backend.dto.common.PagedResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.AuditLogResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.ClaimSummaryResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationLogResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyResponse;
import lk.acpt.Claim_Ease_Backend.entity.AuditLog;
import lk.acpt.Claim_Ease_Backend.entity.NotificationLog;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lk.acpt.Claim_Ease_Backend.mapper.ClaimMapper;
import lk.acpt.Claim_Ease_Backend.mapper.PolicyMapper;
import lk.acpt.Claim_Ease_Backend.repository.AuditLogRepository;
import lk.acpt.Claim_Ease_Backend.repository.ClaimRepository;
import lk.acpt.Claim_Ease_Backend.repository.NotificationLogRepository;
import lk.acpt.Claim_Ease_Backend.repository.PolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Production-grade server-side paginated endpoints designed for 36,500+ claims/year
 * and 180,000+ audit/notification logs/year without loading unbounded result sets.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PagedQueryController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ClaimRepository claimRepository;
    private final PolicyRepository policyRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final ClaimMapper claimMapper;
    private final PolicyMapper policyMapper;

    @GetMapping("/claims/paged")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PagedResponse<ClaimSummaryResponse>>> getPagedClaims(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String search
    ) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ClaimSummaryResponse> result = claimRepository
                .searchPaged(status, district, search, pageable)
                .map(claimMapper::toSummary);
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(result)));
    }

    @GetMapping("/policies/paged")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PagedResponse<PolicyResponse>>> getPagedPolicies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<PolicyResponse> result = policyRepository
                .searchPaged(search, pageable)
                .map(policyMapper::toResponse);
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(result)));
    }

    @GetMapping("/audit-logs/paged")
    @PreAuthorize("hasAnyRole('CLAIMS_MANAGER','ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PagedResponse<AuditLogResponse>>> getPagedAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<AuditLogResponse> result = auditLogRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), safeSize))
                .map(this::toAuditResponse);
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(result)));
    }

    @GetMapping("/notification-logs/paged")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PagedResponse<NotificationLogResponse>>> getPagedNotificationLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(required = false) NotificationChannel channel
    ) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize);
        Page<NotificationLog> raw = (channel != null)
                ? notificationLogRepository.findByChannelOrderByCreatedAtDesc(channel, pageable)
                : notificationLogRepository.findAllByOrderByCreatedAtDesc(pageable);
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(raw.map(this::toNotifLogResponse))));
    }

    private AuditLogResponse toAuditResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .action(log.getAction())
                .performedById(log.getPerformedBy() != null ? log.getPerformedBy().getId() : null)
                .performedByName(log.getPerformedByName())
                .performedRole(log.getPerformedRole())
                .oldValue(log.getOldValue())
                .newValue(log.getNewValue())
                .reason(log.getReason())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private NotificationLogResponse toNotifLogResponse(NotificationLog l) {
        return NotificationLogResponse.builder()
                .id(l.getId())
                .channel(l.getChannel())
                .eventCode(l.getEventCode())
                .claimId(l.getClaimId())
                .claimNumber(l.getClaimNumber())
                .recipientName(l.getRecipientName())
                .recipientTarget(l.getRecipientTarget())
                .subject(l.getSubject())
                .message(l.getMessage())
                .status(l.getStatus())
                .providerResponse(l.getProviderResponse())
                .createdAt(l.getCreatedAt())
                .build();
    }
}
