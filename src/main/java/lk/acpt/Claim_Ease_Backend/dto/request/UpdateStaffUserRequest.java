package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UpdateStaffUserRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;

    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Phone number is required")
    private String phone;

    private String nicNumber;
    private String address;
    private String employeeCode;
    private String department;
    private String designation;
    private String branch;
    private LocalDate joinedDate;
    private LocalDate dateOfBirth;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String staffNotes;

    @NotNull(message = "Role is required")
    private Role role;

    private Boolean isActive;

    // Optional new password (leave blank to keep current password)
    private String newPassword;

    // Assessor-specific fields
    private String district;
    private Double currentLat;
    private Double currentLng;
    private AvailabilityStatus availabilityStatus;
}
