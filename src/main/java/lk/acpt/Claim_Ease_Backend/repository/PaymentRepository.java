package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByClaimId(Long claimId);
    List<Payment> findByClaimIdIn(Collection<Long> claimIds);
    boolean existsByClaimId(Long claimId);
    boolean existsByReferenceNumberIgnoreCase(String referenceNumber);
}
