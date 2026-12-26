package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class FinalBillRequest {
    @NotNull(message = "Final amount is required")
    @DecimalMin(value = "0.01", message = "Final amount must be positive")
    private BigDecimal finalAmount;

    @NotBlank(message = "Invoice URL is required")
    private String invoiceUrl;

    private String varianceNotes;
}
