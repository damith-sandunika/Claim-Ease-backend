package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Policy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PolicyRepository extends JpaRepository<Policy, Long> {
    Optional<Policy> findByPolicyNumberIgnoreCase(String policyNumber);
    boolean existsByPolicyNumberIgnoreCase(String policyNumber);
    List<Policy> findByPolicyholderIdOrderByCreatedAtDesc(Long policyholderId);
    List<Policy> findByHolderNicIgnoreCase(String holderNic);
    List<Policy> findAllByOrderByCreatedAtDesc();

    @Query("SELECT p FROM Policy p WHERE (:search IS NULL OR :search = '' " +
           "OR LOWER(p.policyNumber) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(p.vehicleRegNo) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(p.holderName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(p.holderNic) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Policy> searchPaged(@Param("search") String search, Pageable pageable);
}
