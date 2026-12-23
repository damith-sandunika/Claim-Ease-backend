package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.DocumentLayout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentLayoutRepository extends JpaRepository<DocumentLayout, Long> {
    Optional<DocumentLayout> findByLayoutCode(String layoutCode);
    List<DocumentLayout> findAllByOrderByIdAsc();
}
