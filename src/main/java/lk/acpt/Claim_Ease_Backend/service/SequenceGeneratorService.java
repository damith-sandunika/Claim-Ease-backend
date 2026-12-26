package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.entity.SequenceCounter;
import lk.acpt.Claim_Ease_Backend.repository.SequenceCounterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

/**
 * Concurrency-safe, O(1) sequential code generator backed by a pessimistic row lock
 * in MySQL (sequence_counters table). Eliminates findAll() scans and duplicate-key race conditions.
 */
@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {

    private final SequenceCounterRepository sequenceCounterRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String nextCode(String prefix, Supplier<Long> initialMaxSupplier) {
        String key = prefix.trim().toUpperCase();
        SequenceCounter counter = sequenceCounterRepository.findByKeyForUpdate(key)
                .orElseGet(() -> {
                    long seedVal = initialMaxSupplier != null ? Math.max(0L, initialMaxSupplier.get()) : 0L;
                    return sequenceCounterRepository.saveAndFlush(
                            SequenceCounter.builder().seqKey(key).currentValue(seedVal).build()
                    );
                });

        long next = counter.getCurrentValue() + 1L;
        counter.setCurrentValue(next);
        sequenceCounterRepository.save(counter);
        return key + next;
    }
}
