package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class NotificationTemplateResponse {
    private Long id;
    private String eventCode;
    private String name;
    private String description;
    private String smsBody;
    private String emailSubject;
    private String emailBody;
    private Boolean smsEnabled;
    private Boolean emailEnabled;
    private Instant updatedAt;
}
