package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class NotificationTemplateRequest {
    @NotBlank(message = "Template name is required")
    private String name;

    private String description;

    @NotBlank(message = "SMS body is required")
    private String smsBody;

    @NotBlank(message = "Email subject is required")
    private String emailSubject;

    @NotBlank(message = "Email body is required")
    private String emailBody;

    private Boolean smsEnabled;
    private Boolean emailEnabled;
}
