package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LinkPolicyRequest {
    @NotBlank(message = "Policy number is required")
    private String policyNumber;

    @NotBlank(message = "Vehicle registration number is required")
    private String vehicleRegNo;

    @NotBlank(message = "NIC number is required")
    private String nicNumber;
}
