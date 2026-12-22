package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByClaimId(Long claimId);
    boolean existsByClaimId(Long claimId);
    boolean existsByReferenceNumberIgnoreCase(String referenceNumber);
}
