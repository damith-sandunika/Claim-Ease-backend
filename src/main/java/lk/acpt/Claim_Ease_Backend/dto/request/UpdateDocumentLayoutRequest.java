package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateDocumentLayoutRequest {
    @NotBlank(message = "Layout name is required")
    private String name;

    private String description;

    private String stageLabel;

    private String pageSize;

    private String accentColor;

    private Boolean showLogo;

    private Boolean showBorder;

    private String footerText;

    @NotBlank(message = "Blocks JSON is required")
    private String blocksJson;

    private Boolean isActive;
}
