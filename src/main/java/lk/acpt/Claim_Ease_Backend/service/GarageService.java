package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.CreateGarageRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageResponse;

import java.util.List;

public interface GarageService {
    List<GarageResponse> getAllGarages(String district, Boolean approvedOnly);
    GarageResponse createGarage(CreateGarageRequest request, Long actorId);
    GarageResponse updateApproval(Long garageId, boolean approved, Long actorId);
}
