package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForgotPasswordRequest {
    @NotBlank(message = "Channel is required (EMAIL or SMS)")
    private String channel;

    @NotBlank(message = "Email or mobile number is required")
    private String identifier;
}
