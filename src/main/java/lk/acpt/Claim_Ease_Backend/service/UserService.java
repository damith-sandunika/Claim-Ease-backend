package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.CreateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.UpdateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyholderDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.PolicyholderSummaryResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.StaffDetailResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;

import java.util.List;

public interface UserService {
    List<UserResponse> getAllUsers(Role role);
    List<UserResponse> getStaffUsers(Role role);
    StaffDetailResponse getStaffDetail(Long userId);
    UserResponse updateStaffUser(Long userId, UpdateStaffUserRequest request, Long actorId);
    List<PolicyholderSummaryResponse> getPolicyholders();
    PolicyholderDetailResponse getPolicyholderDetail(Long policyholderId);
    UserResponse createStaffUser(CreateStaffUserRequest request, Long actorId);
    UserResponse updateUserStatus(Long userId, boolean active, Long actorId);
}
