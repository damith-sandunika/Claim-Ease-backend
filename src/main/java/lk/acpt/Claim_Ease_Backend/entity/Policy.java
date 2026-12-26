package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.PolicyStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "policies",
    indexes = {
        @Index(name = "idx_policies_holder", columnList = "policyholder_id"),
        @Index(name = "idx_policies_status_end", columnList = "status, end_date"),
        @Index(name = "idx_policies_vehicle_reg", columnList = "vehicle_reg_no")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_number", nullable = false, unique = true, length = 50)
    private String policyNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policyholder_id")
    private User policyholder;

    @Column(name = "holder_name", nullable = false, length = 120)
    private String holderName;

    @Column(name = "holder_nic", nullable = false, length = 20)
    private String holderNic;

    @Column(name = "holder_phone", length = 25)
    private String holderPhone;

    @Column(name = "holder_email", length = 150)
    private String holderEmail;

    @Column(name = "holder_address", length = 255)
    private String holderAddress;

    @Column(name = "vehicle_reg_no", nullable = false, length = 30)
    private String vehicleRegNo;

    @Column(name = "vehicle_type", nullable = false, length = 40)
    private String vehicleType;

    @Column(name = "vehicle_make", nullable = false, length = 60)
    private String vehicleMake;

    @Column(name = "vehicle_model", nullable = false, length = 60)
    private String vehicleModel;

    @Column(name = "vehicle_year", nullable = false)
    private Integer vehicleYear;

    @Column(name = "chassis_number", length = 80)
    private String chassisNumber;

    @Column(name = "engine_number", length = 80)
    private String engineNumber;

    @Column(name = "vehicle_color", length = 40)
    private String vehicleColor;

    @Column(name = "fuel_type", length = 30)
    private String fuelType;

    @Column(name = "engine_capacity_cc")
    private Integer engineCapacityCc;

    @Column(name = "cover_type", nullable = false, length = 50)
    private String coverType;

    @Column(name = "cover_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal coverAmount;

    @Column(name = "excess_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal excessAmount = BigDecimal.ZERO;

    @Column(name = "annual_premium", precision = 15, scale = 2)
    private BigDecimal annualPremium;

    @Column(name = "no_claim_bonus_percent")
    private Integer noClaimBonusPercent;

    @Column(name = "special_conditions", columnDefinition = "TEXT")
    private String specialConditions;

    @Column(name = "vehicle_photo_urls", columnDefinition = "TEXT")
    private String vehiclePhotoUrls;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PolicyStatus status = PolicyStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.excessAmount == null) {
            this.excessAmount = BigDecimal.ZERO;
        }
        if (this.status == null) {
            this.status = PolicyStatus.ACTIVE;
        }
    }
}
