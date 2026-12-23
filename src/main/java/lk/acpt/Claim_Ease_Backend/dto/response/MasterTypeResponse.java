package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class MasterTypeResponse {
    private Long id;
    private String code;
    private String name;
    private String description;
    private Boolean isActive;
    private Instant createdAt;
}
