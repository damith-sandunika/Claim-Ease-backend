package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.CreateStaffUserRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.Role;

import java.util.List;

public interface UserService {
    List<UserResponse> getAllUsers(Role role);
    UserResponse createStaffUser(CreateStaffUserRequest request, Long actorId);
    UserResponse updateUserStatus(Long userId, boolean active, Long actorId);
}
