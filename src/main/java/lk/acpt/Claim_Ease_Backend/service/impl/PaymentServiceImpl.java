package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.PaymentRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PaymentResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.Payment;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.FinalBillStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationType;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;
import lk.acpt.Claim_Ease_Backend.exception.DuplicateResourceException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.mapper.PaymentMapper;
import lk.acpt.Claim_Ease_Backend.repository.ClaimRepository;
import lk.acpt.Claim_Ease_Backend.repository.FinalBillRepository;
import lk.acpt.Claim_Ease_Backend.repository.PaymentRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.NotificationService;
import lk.acpt.Claim_Ease_Backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final ClaimRepository claimRepository;
    private final PaymentRepository paymentRepository;
    private final FinalBillRepository finalBillRepository;
    private final UserRepository userRepository;
    private final PaymentMapper paymentMapper;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public PaymentResponse recordPayment(Long claimId, PaymentRequest request, Long actorId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        if (claim.getSuspiciousStatus() == SuspiciousStatus.FLAGGED) {
            throw new BusinessRuleException("Cannot record payment while claim has an unresolved suspicious flag");
        }
        if (claim.getStatus() != ClaimStatus.APPROVED && claim.getStatus() != ClaimStatus.FINAL_BILL_SUBMITTED) {
            throw new BusinessRuleException("Payment can only be recorded for APPROVED or FINAL_BILL_SUBMITTED claims");
        }
        if (paymentRepository.existsByClaimId(claimId)) {
            throw new DuplicateResourceException("Payment has already been recorded for this claim");
        }
        if (paymentRepository.existsByReferenceNumberIgnoreCase(request.getReferenceNumber().trim())) {
            throw new DuplicateResourceException("Payment reference number already exists");
        }

        Payment payment = Payment.builder()
                .claim(claim)
                .recipientType(request.getRecipientType())
                .recipientName(request.getRecipientName().trim())
                .paymentMethod(request.getPaymentMethod())
                .referenceNumber(request.getReferenceNumber().trim().toUpperCase())
                .amount(request.getAmount())
                .receiptUrl(request.getReceiptUrl())
                .paidBy(actor)
                .paidAt(Instant.now())
                .build();

        Payment savedPayment = paymentRepository.save(payment);

        finalBillRepository.findByClaimId(claimId).ifPresent(bill -> {
            bill.setStatus(FinalBillStatus.VERIFIED);
            finalBillRepository.save(bill);
        });

        String oldStatus = claim.getStatus().name();
        claim.setStatus(ClaimStatus.PAID);
        claim.setSettledAt(Instant.now());
        claimRepository.save(claim);

        auditLogService.log("CLAIM", claim.getId(), "PAYMENT_RECORDED", actor, oldStatus,
                "PAID | Rs. " + savedPayment.getAmount() + " (" + savedPayment.getReferenceNumber() + ")",
                "Paid to " + savedPayment.getRecipientName() + " via " + savedPayment.getPaymentMethod());

        notificationService.notifyUser(
                claim.getPolicyholder(), claim,
                "PAYMENT_RECORDED",
                "Claim Settled & Paid: " + claim.getClaimNumber(),
                "Payment of Rs. " + savedPayment.getAmount() + " (Ref: " + savedPayment.getReferenceNumber()
                        + ") has been recorded to " + savedPayment.getRecipientName() + ". Your claim is now settled.",
                NotificationType.PAYMENT, true
        );

        return paymentMapper.toResponse(savedPayment);
    }
}
