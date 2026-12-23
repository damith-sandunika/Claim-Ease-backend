package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Data;

@Data
public class UpdateStaffUserRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Phone number is required")
    private String phone;

    private String nicNumber;

    @NotNull(message = "Role is required")
    private Role role;

    private Boolean isActive;

    // Optional new password (leave blank to keep current password)
    private String newPassword;

    // Assessor-specific fields
    private String district;
    private AvailabilityStatus availabilityStatus;
}
