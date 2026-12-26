package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.AssessorReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AssessorReportRepository extends JpaRepository<AssessorReport, Long> {
    Optional<AssessorReport> findByClaimId(Long claimId);
    boolean existsByClaimId(Long claimId);
}
