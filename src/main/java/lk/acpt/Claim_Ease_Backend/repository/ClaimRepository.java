package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findByPolicyholderIdOrderByCreatedAtDesc(Long policyholderId);
    List<Claim> findByPolicyIdOrderByCreatedAtDesc(Long policyId);
    List<Claim> findByAssignedAssessorIdOrderByCreatedAtDesc(Long assessorId);
    List<Claim> findByAssignedOfficerIdOrderByCreatedAtDesc(Long officerId);
    List<Claim> findAllByOrderByCreatedAtDesc();
    List<Claim> findBySuspiciousStatusOrderByCreatedAtDesc(SuspiciousStatus status);
    List<Claim> findByStatusOrderByCreatedAtDesc(ClaimStatus status);
    long countByAssignedAssessorIdAndStatusIn(Long assessorId, Collection<ClaimStatus> statuses);

    @Query("SELECT DISTINCT e.claim FROM GarageEstimate e WHERE e.garage.id = :garageId ORDER BY e.claim.createdAt DESC")
    List<Claim> findClaimsByGarageId(Long garageId);
}
