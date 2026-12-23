package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class DocumentLayoutResponse {
    private Long id;
    private String layoutCode;
    private String name;
    private String description;
    private String category;
    private String stageLabel;
    private String pageSize;
    private String accentColor;
    private Boolean showLogo;
    private Boolean showBorder;
    private String footerText;
    private String blocksJson;
    private Boolean isActive;
    private Instant updatedAt;
}
