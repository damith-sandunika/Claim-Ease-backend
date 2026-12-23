package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.CoverTypeConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CoverTypeConfigRepository extends JpaRepository<CoverTypeConfig, Long> {
    boolean existsByCodeIgnoreCase(String code);
    List<CoverTypeConfig> findByIsActiveTrueOrderByNameAsc();
    List<CoverTypeConfig> findAllByOrderByNameAsc();
}
