package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.AssessorResponse;
import lk.acpt.Claim_Ease_Backend.entity.Assessor;
import org.springframework.stereotype.Component;

@Component
public class AssessorMapper {

    public AssessorResponse toResponse(Assessor assessor, long activeCases) {
        if (assessor == null) return null;
        return AssessorResponse.builder()
                .id(assessor.getId())
                .userId(assessor.getUser().getId())
                .fullName(assessor.getUser().getFullName())
                .email(assessor.getUser().getEmail())
                .phone(assessor.getUser().getPhone())
                .district(assessor.getDistrict())
                .currentLat(assessor.getCurrentLat())
                .currentLng(assessor.getCurrentLng())
                .availabilityStatus(assessor.getAvailabilityStatus())
                .activeCases(activeCases)
                .updatedAt(assessor.getUpdatedAt())
                .build();
    }
}
