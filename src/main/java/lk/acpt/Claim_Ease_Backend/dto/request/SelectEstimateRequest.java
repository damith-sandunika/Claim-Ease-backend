package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelectEstimateRequest {
    @NotNull(message = "Recommended payout amount is required")
    @DecimalMin(value = "0.01", message = "Recommended amount must be positive")
    private BigDecimal recommendedAmount;

    private String notes;
}
