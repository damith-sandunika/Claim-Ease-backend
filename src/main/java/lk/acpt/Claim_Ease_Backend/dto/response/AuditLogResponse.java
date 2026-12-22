package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class AuditLogResponse {
    private Long id;
    private String entityType;
    private Long entityId;
    private String action;
    private Long performedById;
    private String performedByName;
    private String performedRole;
    private String oldValue;
    private String newValue;
    private String reason;
    private Instant createdAt;
}
