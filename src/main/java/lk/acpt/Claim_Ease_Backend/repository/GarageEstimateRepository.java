package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.GarageEstimate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GarageEstimateRepository extends JpaRepository<GarageEstimate, Long> {
    List<GarageEstimate> findByClaimIdOrderByRequestedAtAsc(Long claimId);
    List<GarageEstimate> findByGarageIdOrderByRequestedAtDesc(Long garageId);
    Optional<GarageEstimate> findByClaimIdAndGarageId(Long claimId, Long garageId);
    boolean existsByClaimIdAndGarageId(Long claimId, Long garageId);
}
