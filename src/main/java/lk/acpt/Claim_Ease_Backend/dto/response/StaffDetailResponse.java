package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class StaffDetailResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String nicNumber;
    private String address;
    private Role role;
    private Boolean isActive;
    private Instant createdAt;
    private AssessorResponse assessorProfile;
    private List<ClaimSummaryResponse> assignedJobs;
    private List<AuditLogResponse> recentActivity;
}
