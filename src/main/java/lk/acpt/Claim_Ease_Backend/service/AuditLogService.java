package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.response.AuditLogResponse;
import lk.acpt.Claim_Ease_Backend.entity.User;

import java.util.List;

public interface AuditLogService {
    void log(String entityType, Long entityId, String action, User actor, String oldValue, String newValue, String reason);
    List<AuditLogResponse> getRecentLogs();
    List<AuditLogResponse> getLogsForEntity(String entityType, Long entityId);
}
