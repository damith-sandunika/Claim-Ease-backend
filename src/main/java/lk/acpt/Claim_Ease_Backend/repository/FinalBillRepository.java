package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.FinalBill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FinalBillRepository extends JpaRepository<FinalBill, Long> {
    Optional<FinalBill> findByClaimId(Long claimId);
    boolean existsByClaimId(Long claimId);
}
