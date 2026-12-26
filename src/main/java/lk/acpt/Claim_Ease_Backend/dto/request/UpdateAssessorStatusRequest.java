package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lombok.Data;

@Data
public class UpdateAssessorStatusRequest {
    @NotNull(message = "Availability status is required")
    private AvailabilityStatus availabilityStatus;

    private String district;
    private Double currentLat;
    private Double currentLng;
}
