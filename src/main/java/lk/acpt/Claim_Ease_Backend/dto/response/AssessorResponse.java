package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.AvailabilityStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class AssessorResponse {
    private Long id;
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String district;
    private Double currentLat;
    private Double currentLng;
    private AvailabilityStatus availabilityStatus;
    private Long activeCases;
    private Instant updatedAt;
}
