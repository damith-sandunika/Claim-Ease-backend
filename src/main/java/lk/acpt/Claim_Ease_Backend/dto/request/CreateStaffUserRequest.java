package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateStaffUserRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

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

    // Optional assessor-specific fields when role == ASSESSOR
    private String district;
    private Double currentLat;
    private Double currentLng;
}
