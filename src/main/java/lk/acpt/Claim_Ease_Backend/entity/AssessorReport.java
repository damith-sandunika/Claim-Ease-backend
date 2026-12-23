package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.AssessmentRecommendation;
import lk.acpt.Claim_Ease_Backend.entity.enums.DamageSeverity;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "assessor_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessorReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false, unique = true)
    private Claim claim;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessor_id", nullable = false)
    private Assessor assessor;

    @Column(name = "site_visit_time", nullable = false)
    private LocalDateTime siteVisitTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "damage_severity", nullable = false, length = 25)
    private DamageSeverity damageSeverity;

    @Column(name = "damage_description", nullable = false, columnDefinition = "TEXT")
    private String damageDescription;

    @Column(name = "estimated_repair_cost", nullable = false, precision = 15, scale = 2)
    private BigDecimal estimatedRepairCost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AssessmentRecommendation recommendation;

    @Column(columnDefinition = "TEXT")
    private String notes;

    // On-site incident, driver, police & technical verification details
    @Column(name = "accident_type", length = 60)
    private String accidentType;

    @Column(name = "weather_condition", length = 50)
    private String weatherCondition;

    @Column(name = "odometer_km")
    private Integer odometerKm;

    @Column(name = "vehicle_drivable")
    private Boolean vehicleDrivable;

    @Column(name = "driver_name", length = 120)
    private String driverName;

    @Column(name = "driver_license_no", length = 50)
    private String driverLicenseNo;

    @Column(name = "driver_license_status", length = 30)
    private String driverLicenseStatus;

    @Column(name = "driver_phone", length = 25)
    private String driverPhone;

    @Column(name = "docs_verified")
    private Boolean docsVerified;

    @Column(name = "alcohol_suspected")
    private Boolean alcoholSuspected;

    @Column(name = "police_station", length = 100)
    private String policeStation;

    @Column(name = "police_report_no", length = 80)
    private String policeReportNo;

    @Column(name = "injuries_reported")
    private Boolean injuriesReported;

    @Column(name = "injury_details", columnDefinition = "TEXT")
    private String injuryDetails;

    @Column(name = "third_party_involved")
    private Boolean thirdPartyInvolved;

    @Column(name = "third_party_details", columnDefinition = "TEXT")
    private String thirdPartyDetails;

    @Column(name = "damaged_parts", columnDefinition = "TEXT")
    private String damagedParts;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @PrePersist
    protected void onCreate() {
        if (this.submittedAt == null) {
            this.submittedAt = Instant.now();
        }
    }
}
