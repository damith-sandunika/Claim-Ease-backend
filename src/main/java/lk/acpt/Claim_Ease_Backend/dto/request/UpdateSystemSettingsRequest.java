package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;

@Data
public class UpdateSystemSettingsRequest {
    @NotEmpty(message = "Settings map cannot be empty")
    private Map<String, String> settings;
}
