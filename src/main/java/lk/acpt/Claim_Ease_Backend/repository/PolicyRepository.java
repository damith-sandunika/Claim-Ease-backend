package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Policy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PolicyRepository extends JpaRepository<Policy, Long> {
    Optional<Policy> findByPolicyNumberIgnoreCase(String policyNumber);
    boolean existsByPolicyNumberIgnoreCase(String policyNumber);
    List<Policy> findByPolicyholderIdOrderByCreatedAtDesc(Long policyholderId);
    List<Policy> findByHolderNicIgnoreCase(String holderNic);
    List<Policy> findAllByOrderByCreatedAtDesc();
}
