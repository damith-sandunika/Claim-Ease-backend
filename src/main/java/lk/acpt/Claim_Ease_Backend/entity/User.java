package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_phone", columnList = "phone"),
        @Index(name = "idx_user_role_active", columnList = "role, is_active")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "nic_number", unique = true, length = 20)
    private String nicNumber;

    @Column(length = 255)
    private String address;

    @Column(name = "employee_code", unique = true, length = 30)
    private String employeeCode;

    @Column(length = 80)
    private String department;

    @Column(length = 80)
    private String designation;

    @Column(length = 80)
    private String branch;

    @Column(name = "joined_date")
    private LocalDate joinedDate;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "emergency_contact_name", length = 120)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 20)
    private String emergencyContactPhone;

    @Column(name = "staff_notes", columnDefinition = "TEXT")
    private String staffNotes;

    @Column(name = "profile_image_url", length = 500)
    private String profileImageUrl;

    @Column(name = "expo_push_token", length = 255)
    private String expoPushToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.isActive == null) {
            this.isActive = true;
        }
    }
}
