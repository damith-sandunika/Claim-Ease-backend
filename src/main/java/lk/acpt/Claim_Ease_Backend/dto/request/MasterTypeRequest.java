package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MasterTypeRequest {
    @NotBlank(message = "Code is required")
    private String code;

    @NotBlank(message = "Display name is required")
    private String name;

    private String description;
    private Boolean isActive;
}
