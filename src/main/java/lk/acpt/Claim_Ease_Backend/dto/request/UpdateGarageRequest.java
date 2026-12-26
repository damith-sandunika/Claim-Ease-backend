package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateGarageRequest {
    @NotBlank(message = "Garage name is required")
    private String name;

    @NotBlank(message = "Registration number is required")
    private String registrationNo;

    @NotBlank(message = "District is required")
    private String district;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "Contact phone is required")
    private String contactPhone;

    @Email(message = "Valid login email is required")
    private String email;

    private Double latitude;
    private Double longitude;
    private Boolean isApproved;
    private Boolean accountActive;
    private String newPassword;
}
