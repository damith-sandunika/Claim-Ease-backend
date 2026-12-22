package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "approval_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_name", nullable = false, length = 100)
    private String ruleName;

    @Column(name = "min_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", precision = 15, scale = 2)
    private BigDecimal maxAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_role", nullable = false, length = 30)
    private Role requiredRole;

    @Column(name = "level_order", nullable = false)
    private Integer levelOrder;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void onTouch() {
        this.updatedAt = Instant.now();
        if (this.isActive == null) this.isActive = true;
    }
}
