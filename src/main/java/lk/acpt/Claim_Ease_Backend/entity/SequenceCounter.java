package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "sequence_counters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SequenceCounter {

    @Id
    @Column(name = "seq_key", nullable = false, length = 30)
    private String seqKey;

    @Column(name = "current_value", nullable = false)
    private Long currentValue;
}
