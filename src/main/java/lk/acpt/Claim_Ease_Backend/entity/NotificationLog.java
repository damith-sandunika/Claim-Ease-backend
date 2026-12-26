package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.DispatchStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
    name = "notification_logs",
    indexes = {
        @Index(name = "idx_notif_logs_channel_created", columnList = "channel, created_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private NotificationChannel channel;

    @Column(name = "event_code", length = 60)
    private String eventCode;

    @Column(name = "claim_id")
    private Long claimId;

    @Column(name = "claim_number", length = 50)
    private String claimNumber;

    @Column(name = "recipient_name", length = 120)
    private String recipientName;

    @Column(name = "recipient_target", nullable = false, length = 150)
    private String recipientTarget;

    @Column(length = 200)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DispatchStatus status;

    @Column(name = "provider_response", columnDefinition = "TEXT")
    private String providerResponse;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }
}
