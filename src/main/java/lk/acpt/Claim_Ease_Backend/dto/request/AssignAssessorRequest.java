package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignAssessorRequest {
    @NotNull(message = "Assessor ID is required")
    private Long assessorId;

    @NotBlank(message = "Reason for assignment/reassignment is required")
    private String reason;
}
