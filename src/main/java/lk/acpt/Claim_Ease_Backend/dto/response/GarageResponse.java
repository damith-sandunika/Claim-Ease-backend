package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class GarageResponse {
    private Long id;
    private Long userId;
    private String name;
    private String registrationNo;
    private String district;
    private String address;
    private Double latitude;
    private Double longitude;
    private String contactPhone;
    private String email;
    private Boolean isApproved;
    private Instant createdAt;
}
