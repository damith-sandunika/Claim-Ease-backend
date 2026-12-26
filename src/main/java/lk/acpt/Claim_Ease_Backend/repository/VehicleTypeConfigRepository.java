package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.VehicleTypeConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleTypeConfigRepository extends JpaRepository<VehicleTypeConfig, Long> {
    boolean existsByCodeIgnoreCase(String code);
    List<VehicleTypeConfig> findByIsActiveTrueOrderByNameAsc();
    List<VehicleTypeConfig> findAllByOrderByNameAsc();
}
