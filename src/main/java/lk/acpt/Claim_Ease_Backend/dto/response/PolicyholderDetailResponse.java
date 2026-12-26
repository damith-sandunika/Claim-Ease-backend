package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class PolicyholderDetailResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String nicNumber;
    private String address;
    private String profileImageUrl;
    private Boolean isActive;
    private Instant createdAt;
    private List<PolicyResponse> policies;
    private List<ClaimSummaryResponse> claims;
}
