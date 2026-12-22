package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.ClaimApproval;
import lk.acpt.Claim_Ease_Backend.entity.enums.ApprovalDecision;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimApprovalRepository extends JpaRepository<ClaimApproval, Long> {
    List<ClaimApproval> findByClaimIdOrderByLevelOrderAsc(Long claimId);
    List<ClaimApproval> findByRequiredRoleAndDecisionOrderByIdDesc(Role role, ApprovalDecision decision);
    void deleteByClaimIdAndDecision(Long claimId, ApprovalDecision decision);
}
