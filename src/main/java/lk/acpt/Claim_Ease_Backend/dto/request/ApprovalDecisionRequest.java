package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.ApprovalDecision;
import lombok.Data;

@Data
public class ApprovalDecisionRequest {
    @NotNull(message = "Decision is required")
    private ApprovalDecision decision;

    @NotBlank(message = "Comments / reason is required")
    private String comments;
}
