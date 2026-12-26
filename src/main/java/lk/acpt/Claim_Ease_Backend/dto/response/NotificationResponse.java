package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class NotificationResponse {
    private Long id;
    private Long claimId;
    private String claimNumber;
    private String vehicleImageUrl;
    private String title;
    private String message;
    private NotificationType type;
    private Boolean isRead;
    private Boolean emailSent;
    private Instant createdAt;
}
