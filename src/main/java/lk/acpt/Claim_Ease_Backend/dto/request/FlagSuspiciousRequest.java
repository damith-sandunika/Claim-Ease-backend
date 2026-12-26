package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FlagSuspiciousRequest {
    @NotBlank(message = "Suspicious category is required")
    private String category;

    @NotBlank(message = "Detailed reason is required")
    private String reason;
}
