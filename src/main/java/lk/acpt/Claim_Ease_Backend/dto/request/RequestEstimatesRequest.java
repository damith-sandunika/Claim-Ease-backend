package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class RequestEstimatesRequest {
    @NotEmpty(message = "Select at least one approved garage")
    private List<Long> garageIds;
}
