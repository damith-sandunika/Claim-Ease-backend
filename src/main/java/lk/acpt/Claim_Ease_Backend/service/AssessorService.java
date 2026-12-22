package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.UpdateAssessorStatusRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AssessorResponse;
import lk.acpt.Claim_Ease_Backend.entity.Assessor;

import java.util.List;
import java.util.Optional;

public interface AssessorService {
    List<AssessorResponse> getAllAssessors();
    AssessorResponse getMyAssessorProfile(Long userId);
    AssessorResponse updateMyStatus(Long userId, UpdateAssessorStatusRequest request);
    Optional<Assessor> findNearestAvailableAssessor(Double accidentLat, Double accidentLng, String district);
}
