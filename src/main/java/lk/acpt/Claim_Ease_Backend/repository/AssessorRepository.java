package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Assessor;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AssessorRepository extends JpaRepository<Assessor, Long> {
    Optional<Assessor> findByUserId(Long userId);

    @Query("SELECT a FROM Assessor a JOIN FETCH a.user u WHERE a.availabilityStatus = :status AND u.isActive = true")
    List<Assessor> findAvailableActiveAssessors(AvailabilityStatus status);

    @Query("SELECT a FROM Assessor a JOIN FETCH a.user u")
    List<Assessor> findAllWithUser();
}
