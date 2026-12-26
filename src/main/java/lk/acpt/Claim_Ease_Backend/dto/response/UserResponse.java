package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String employeeCode;
    private String fullName;
    private String email;
    private String phone;
    private String nicNumber;
    private String address;
    private String department;
    private String designation;
    private String branch;
    private LocalDate joinedDate;
    private LocalDate dateOfBirth;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String staffNotes;
    private String profileImageUrl;
    private Role role;
    private Boolean isActive;
    private Instant createdAt;
}
