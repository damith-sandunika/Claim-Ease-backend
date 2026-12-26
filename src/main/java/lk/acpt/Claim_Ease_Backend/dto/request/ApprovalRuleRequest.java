package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ApprovalRuleRequest {
    @NotBlank(message = "Rule name is required")
    private String ruleName;

    @NotNull(message = "Minimum amount is required")
    @DecimalMin(value = "0.00")
    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    @NotNull(message = "Required role is required")
    private Role requiredRole;

    @NotNull(message = "Level order is required")
    @Min(1)
    private Integer levelOrder;

    private Boolean isActive;
}
