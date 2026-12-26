package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.PaymentRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PaymentResponse;

public interface PaymentService {
    PaymentResponse recordPayment(Long claimId, PaymentRequest request, Long actorId);
}
