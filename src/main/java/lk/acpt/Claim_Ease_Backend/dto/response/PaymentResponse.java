package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.PaymentMethod;
import lk.acpt.Claim_Ease_Backend.entity.enums.RecipientType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private Long claimId;
    private RecipientType recipientType;
    private String recipientName;
    private PaymentMethod paymentMethod;
    private String referenceNumber;
    private BigDecimal amount;
    private String receiptUrl;
    private Long paidById;
    private String paidByName;
    private Instant paidAt;
}
