package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "repair_cost_benchmarks", indexes = {
        @Index(name = "idx_rcb_vehicle_part", columnList = "vehicle_type, part_name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepairCostBenchmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_type", nullable = false, length = 40)
    private String vehicleType;

    @Column(name = "part_name", nullable = false, length = 100)
    private String partName;

    @Column(name = "angle_zone", nullable = false, length = 20)
    private String angleZone; // FRONT, REAR, LEFT, RIGHT

    @Column(name = "min_cost_rs", nullable = false, precision = 12, scale = 2)
    private BigDecimal minCostRs;

    @Column(name = "max_cost_rs", nullable = false, precision = 12, scale = 2)
    private BigDecimal maxCostRs;

    @Column(name = "typical_labor_rs", nullable = false, precision = 12, scale = 2)
    private BigDecimal typicalLaborRs;
}
