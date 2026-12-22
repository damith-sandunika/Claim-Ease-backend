package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.PaymentResponse;
import lk.acpt.Claim_Ease_Backend.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponse toResponse(Payment p) {
        if (p == null) return null;
        return PaymentResponse.builder()
                .id(p.getId())
                .claimId(p.getClaim().getId())
                .recipientType(p.getRecipientType())
                .recipientName(p.getRecipientName())
                .paymentMethod(p.getPaymentMethod())
                .referenceNumber(p.getReferenceNumber())
                .amount(p.getAmount())
                .receiptUrl(p.getReceiptUrl())
                .paidById(p.getPaidBy().getId())
                .paidByName(p.getPaidBy().getFullName())
                .paidAt(p.getPaidAt())
                .build();
    }
}
