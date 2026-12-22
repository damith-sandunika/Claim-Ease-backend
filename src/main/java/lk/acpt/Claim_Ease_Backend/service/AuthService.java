package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.LoginRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RegisterRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AuthResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserResponse getCurrentUser(Long userId);
}
