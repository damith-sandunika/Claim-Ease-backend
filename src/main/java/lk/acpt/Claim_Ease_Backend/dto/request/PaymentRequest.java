package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.PaymentMethod;
import lk.acpt.Claim_Ease_Backend.entity.enums.RecipientType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentRequest {
    @NotNull(message = "Recipient type is required")
    private RecipientType recipientType;

    @NotBlank(message = "Recipient name is required")
    private String recipientName;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    @NotBlank(message = "Reference number is required")
    private String referenceNumber;

    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    private BigDecimal amount;

    private String receiptUrl;
}
