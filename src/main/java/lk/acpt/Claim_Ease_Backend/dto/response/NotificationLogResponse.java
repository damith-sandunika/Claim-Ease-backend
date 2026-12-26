package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.DispatchStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class NotificationLogResponse {
    private Long id;
    private NotificationChannel channel;
    private String eventCode;
    private Long claimId;
    private String claimNumber;
    private String recipientName;
    private String recipientTarget;
    private String subject;
    private String message;
    private DispatchStatus status;
    private String providerResponse;
    private Instant createdAt;
}
