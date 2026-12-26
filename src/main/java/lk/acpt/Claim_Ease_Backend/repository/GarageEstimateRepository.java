package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.GarageEstimate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GarageEstimateRepository extends JpaRepository<GarageEstimate, Long> {
    List<GarageEstimate> findByClaimIdOrderByRequestedAtAsc(Long claimId);
    List<GarageEstimate> findByGarageIdOrderByRequestedAtDesc(Long garageId);
    Optional<GarageEstimate> findByClaimIdAndGarageId(Long claimId, Long garageId);
    boolean existsByClaimIdAndGarageId(Long claimId, Long garageId);

    @Query("SELECT AVG(e.totalAmount), COUNT(e) FROM GarageEstimate e " +
           "WHERE e.totalAmount IS NOT NULL " +
           "AND e.status IN (lk.acpt.Claim_Ease_Backend.entity.enums.EstimateStatus.SELECTED, lk.acpt.Claim_Ease_Backend.entity.enums.EstimateStatus.SUBMITTED) " +
           "AND (:vehicleType IS NULL OR UPPER(e.claim.policy.vehicleType) = UPPER(:vehicleType))")
    List<Object[]> findBenchmarkStatsByVehicleType(@Param("vehicleType") String vehicleType);
}
