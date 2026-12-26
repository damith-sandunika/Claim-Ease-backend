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
                .holderPhone(policy.getHolderPhone())
                .holderEmail(policy.getHolderEmail())
                .holderAddress(policy.getHolderAddress())
                .vehicleRegNo(policy.getVehicleRegNo())
                .vehicleType(policy.getVehicleType())
                .vehicleMake(policy.getVehicleMake())
                .vehicleModel(policy.getVehicleModel())
                .vehicleYear(policy.getVehicleYear())
                .chassisNumber(policy.getChassisNumber())
                .engineNumber(policy.getEngineNumber())
                .vehicleColor(policy.getVehicleColor())
                .fuelType(policy.getFuelType())
                .engineCapacityCc(policy.getEngineCapacityCc())
                .coverType(policy.getCoverType())
                .coverAmount(policy.getCoverAmount())
                .excessAmount(policy.getExcessAmount())
                .annualPremium(policy.getAnnualPremium())
                .noClaimBonusPercent(policy.getNoClaimBonusPercent())
                .specialConditions(policy.getSpecialConditions())
                .vehiclePhotoUrls(parsePhotoUrls(policy.getVehiclePhotoUrls()))
                .startDate(policy.getStartDate())
                .endDate(policy.getEndDate())
                .status(policy.getStatus())
                .createdAt(policy.getCreatedAt())
                .build();
    }

    private java.util.List<String> parsePhotoUrls(String raw) {
        if (raw == null || raw.isBlank()) return java.util.List.of();
        return java.util.Arrays.stream(raw.split("\\r?\\n"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }
}
