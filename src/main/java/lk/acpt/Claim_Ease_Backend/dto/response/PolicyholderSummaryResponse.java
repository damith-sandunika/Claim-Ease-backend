package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class PolicyholderSummaryResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String nicNumber;
    private String address;
    private String profileImageUrl;
    private Boolean isActive;
    private long policyCount;
    private long claimCount;
    private Instant createdAt;
}
