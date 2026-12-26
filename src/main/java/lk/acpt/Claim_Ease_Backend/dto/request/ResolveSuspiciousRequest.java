package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lombok.Data;

@Data
public class ResolveSuspiciousRequest {
    @NotNull(message = "Resolution status (CLEARED or CONFIRMED_FRAUD) is required")
    private SuspiciousStatus resolution;

    @NotBlank(message = "Resolution notes are required")
    private String notes;
}
