package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("SELECT c FROM Claim c JOIN FETCH c.policy ORDER BY c.createdAt DESC")
    List<Claim> findAllWithPolicyOrderByCreatedAtDesc();

    @Query(
        value = "SELECT c FROM Claim c JOIN FETCH c.policy p JOIN FETCH c.policyholder h " +
                "WHERE (:status IS NULL OR c.status = :status) " +
                "AND (:district IS NULL OR :district = '' OR LOWER(c.district) = LOWER(:district)) " +
                "AND (:search IS NULL OR :search = '' OR LOWER(c.claimNumber) LIKE LOWER(CONCAT('%', :search, '%')) " +
                "     OR LOWER(p.vehicleRegNo) LIKE LOWER(CONCAT('%', :search, '%')) " +
                "     OR LOWER(h.fullName) LIKE LOWER(CONCAT('%', :search, '%')))",
        countQuery = "SELECT COUNT(c) FROM Claim c JOIN c.policy p JOIN c.policyholder h " +
                "WHERE (:status IS NULL OR c.status = :status) " +
                "AND (:district IS NULL OR :district = '' OR LOWER(c.district) = LOWER(:district)) " +
                "AND (:search IS NULL OR :search = '' OR LOWER(c.claimNumber) LIKE LOWER(CONCAT('%', :search, '%')) " +
                "     OR LOWER(p.vehicleRegNo) LIKE LOWER(CONCAT('%', :search, '%')) " +
                "     OR LOWER(h.fullName) LIKE LOWER(CONCAT('%', :search, '%')))"
    )
    Page<Claim> searchPaged(
            @Param("status") ClaimStatus status,
            @Param("district") String district,
            @Param("search") String search,
            Pageable pageable
    );
}
