package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.Garage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface GarageRepository extends JpaRepository<Garage, Long> {
    Optional<Garage> findByUserId(Long userId);
    boolean existsByRegistrationNoIgnoreCase(String registrationNo);
    List<Garage> findByIsApprovedTrue();
    List<Garage> findByDistrictIgnoreCaseAndIsApprovedTrue(String district);

    @Query("SELECT g FROM Garage g JOIN FETCH g.user")
    List<Garage> findAllWithUser();
}
