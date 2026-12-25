package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.ForgotPasswordRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.GoogleLoginRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.LoginRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.RegisterRequest;
import lk.acpt.Claim_Ease_Backend.dto.request.ResetPasswordRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.AuthResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse googleLogin(GoogleLoginRequest request);
    UserResponse getCurrentUser(Long userId);
    String requestPasswordReset(ForgotPasswordRequest request);
    void resetPassword(ResetPasswordRequest request);
}
