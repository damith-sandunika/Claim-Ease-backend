package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SystemSettingResponse {
    private Long id;
    private String settingKey;
    private String settingValue;
    private String category;
    private String label;
    private String description;
    private Boolean isSecret;
    private Instant updatedAt;
}
