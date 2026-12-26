package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class ApprovalRuleResponse {
    private Long id;
    private String ruleName;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private Role requiredRole;
    private Integer levelOrder;
    private Boolean isActive;
    private Instant updatedAt;
}
