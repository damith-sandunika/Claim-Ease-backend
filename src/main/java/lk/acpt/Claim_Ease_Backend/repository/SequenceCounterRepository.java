package lk.acpt.Claim_Ease_Backend.repository;

import jakarta.persistence.LockModeType;
import lk.acpt.Claim_Ease_Backend.entity.SequenceCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SequenceCounterRepository extends JpaRepository<SequenceCounter, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SequenceCounter s WHERE s.seqKey = :key")
    Optional<SequenceCounter> findByKeyForUpdate(@Param("key") String key);
}
