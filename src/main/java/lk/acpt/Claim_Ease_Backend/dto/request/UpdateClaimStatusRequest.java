package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lombok.Data;

@Data
public class UpdateClaimStatusRequest {
    @NotNull(message = "Status is required")
    private ClaimStatus status;

    private String reason;
}
