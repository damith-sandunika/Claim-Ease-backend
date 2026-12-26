package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.GarageResponse;
import lk.acpt.Claim_Ease_Backend.entity.Garage;
import org.springframework.stereotype.Component;

@Component
public class GarageMapper {

    public GarageResponse toResponse(Garage g) {
        if (g == null) return null;
        return GarageResponse.builder()
                .id(g.getId())
                .userId(g.getUser().getId())
                .name(g.getName())
                .registrationNo(g.getRegistrationNo())
                .district(g.getDistrict())
                .address(g.getAddress())
                .latitude(g.getLatitude())
                .longitude(g.getLongitude())
                .contactPhone(g.getContactPhone())
                .email(g.getUser().getEmail())
                .isApproved(g.getIsApproved())
                .createdAt(g.getCreatedAt())
                .build();
    }
}
