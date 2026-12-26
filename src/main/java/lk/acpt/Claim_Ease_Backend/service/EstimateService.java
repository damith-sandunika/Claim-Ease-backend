package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.FinalBillRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RequestEstimatesRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.SelectEstimateRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.SubmitEstimateRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.EstimateComparisonResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.FinalBillResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageEstimateResponse;

import java.util.List;

public interface EstimateService {
    List<GarageEstimateResponse> requestEstimates(Long claimId, RequestEstimatesRequest request, Long actorId);
    List<GarageEstimateResponse> getMyGarageEstimates(Long garageUserId);
    GarageEstimateResponse submitEstimate(Long claimId, SubmitEstimateRequest request, Long garageUserId);
    EstimateComparisonResponse compareEstimates(Long claimId);
    GarageEstimateResponse selectEstimateAndRouteForApproval(Long claimId, Long estimateId, SelectEstimateRequest request, Long actorId);
    FinalBillResponse submitFinalBill(Long claimId, FinalBillRequest request, Long garageUserId);
}
