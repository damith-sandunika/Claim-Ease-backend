package lk.acpt.Claim_Ease_Backend.dto.request;

import lombok.Data;

@Data
public class GoogleLoginRequest {
    private String idToken;
    private String accessToken;
}
