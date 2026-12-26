package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.RepairCostBenchmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepairCostBenchmarkRepository extends JpaRepository<RepairCostBenchmark, Long> {
    List<RepairCostBenchmark> findByVehicleTypeIgnoreCase(String vehicleType);
}
