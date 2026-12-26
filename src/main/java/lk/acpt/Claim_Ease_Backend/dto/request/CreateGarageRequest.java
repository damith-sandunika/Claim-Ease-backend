package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateGarageRequest {
    @NotBlank(message = "Garage name is required")
    private String name;

    @NotBlank(message = "Business registration number is required")
    private String registrationNo;

    @NotBlank(message = "District is required")
    private String district;

    @NotBlank(message = "Address is required")
    private String address;

    private Double latitude;
    private Double longitude;

    @NotBlank(message = "Contact phone is required")
    private String contactPhone;

    @NotBlank(message = "Login email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Login password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;
}
