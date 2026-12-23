package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.MasterTypeRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.MasterTypeResponse;

import java.util.List;

public interface MasterDataService {
    List<MasterTypeResponse> getVehicleTypes(boolean activeOnly);
    MasterTypeResponse getVehicleTypeById(Long id);
    MasterTypeResponse createVehicleType(MasterTypeRequest request, Long actorId);
    MasterTypeResponse updateVehicleType(Long id, MasterTypeRequest request, Long actorId);

    List<MasterTypeResponse> getCoverTypes(boolean activeOnly);
    MasterTypeResponse getCoverTypeById(Long id);
    MasterTypeResponse createCoverType(MasterTypeRequest request, Long actorId);
    MasterTypeResponse updateCoverType(Long id, MasterTypeRequest request, Long actorId);
}
