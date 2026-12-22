package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.PolicyResponse;
import lk.acpt.Claim_Ease_Backend.entity.Policy;
import org.springframework.stereotype.Component;

@Component
public class PolicyMapper {

    public PolicyResponse toResponse(Policy policy) {
        if (policy == null) return null;
        return PolicyResponse.builder()
                .id(policy.getId())
                .policyNumber(policy.getPolicyNumber())
                .policyholderId(policy.getPolicyholder() != null ? policy.getPolicyholder().getId() : null)
                .holderName(policy.getHolderName())
                .holderNic(policy.getHolderNic())
                .vehicleRegNo(policy.getVehicleRegNo())
                .vehicleType(policy.getVehicleType())
                .vehicleMake(policy.getVehicleMake())
                .vehicleModel(policy.getVehicleModel())
                .vehicleYear(policy.getVehicleYear())
                .coverType(policy.getCoverType())
                .coverAmount(policy.getCoverAmount())
                .excessAmount(policy.getExcessAmount())
                .startDate(policy.getStartDate())
                .endDate(policy.getEndDate())
                .status(policy.getStatus())
                .createdAt(policy.getCreatedAt())
                .build();
    }
}
