package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.SuspiciousStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "claims")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_number", nullable = false, unique = true, length = 50)
    private String claimNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policyholder_id", nullable = false)
    private User policyholder;

    @Column(name = "accident_date", nullable = false)
    private LocalDateTime accidentDate;

    @Column(name = "accident_lat")
    private Double accidentLat;

    @Column(name = "accident_lng")
    private Double accidentLng;

    @Column(nullable = false, length = 50)
    private String district;

    @Column(name = "location_address", nullable = false, length = 255)
    private String locationAddress;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "police_report_no", length = 80)
    private String policeReportNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ClaimStatus status = ClaimStatus.REPORTED;

    @Column(name = "policy_check_passed", nullable = false)
    private Boolean policyCheckPassed;

    @Column(name = "policy_check_notes", columnDefinition = "TEXT")
    private String policyCheckNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_assessor_id")
    private Assessor assignedAssessor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_officer_id")
    private User assignedOfficer;

    @Column(name = "selected_estimate_id")
    private Long selectedEstimateId;

    @Column(name = "recommended_amount", precision = 15, scale = 2)
    private BigDecimal recommendedAmount;

    @Column(name = "approved_amount", precision = 15, scale = 2)
    private BigDecimal approvedAmount;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "is_suspicious", nullable = false)
    @Builder.Default
    private Boolean isSuspicious = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "suspicious_status", nullable = false, length = 25)
    @Builder.Default
    private SuspiciousStatus suspiciousStatus = SuspiciousStatus.NONE;

    @Column(name = "suspicious_category", length = 60)
    private String suspiciousCategory;

    @Column(name = "suspicious_reason", columnDefinition = "TEXT")
    private String suspiciousReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suspicious_flagged_by")
    private User suspiciousFlaggedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suspicious_resolved_by")
    private User suspiciousResolvedBy;

    @Column(name = "suspicious_resolution_notes", columnDefinition = "TEXT")
    private String suspiciousResolutionNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = ClaimStatus.REPORTED;
        if (this.isSuspicious == null) this.isSuspicious = false;
        if (this.suspiciousStatus == null) this.suspiciousStatus = SuspiciousStatus.NONE;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
