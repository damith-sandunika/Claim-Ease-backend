package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.LinkPolicyRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.PolicyRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyResponse;

import java.util.List;

public interface PolicyService {
    PolicyResponse createPolicy(PolicyRequest request, Long actorId);
    PolicyResponse updatePolicy(Long policyId, PolicyRequest request, Long actorId);
    List<PolicyResponse> getAllPolicies();
    List<PolicyResponse> getMyPolicies(Long policyholderId);
    List<PolicyResponse> getExpiringPolicies(Long requesterId, int withinDays);
    PolicyResponse linkPolicy(LinkPolicyRequest request, Long policyholderId);
    PolicyResponse getPolicyById(Long policyId, Long requesterId);
    PolicyResponse uploadVehiclePhoto(Long policyId, org.springframework.web.multipart.MultipartFile file, String angle, Long actorId);
    PolicyResponse removeVehiclePhoto(Long policyId, String photoUrl, Long actorId);
}
