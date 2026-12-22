package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.ApprovalRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRuleRepository extends JpaRepository<ApprovalRule, Long> {
    List<ApprovalRule> findByIsActiveTrueOrderByLevelOrderAsc();
    List<ApprovalRule> findAllByOrderByLevelOrderAsc();
}
