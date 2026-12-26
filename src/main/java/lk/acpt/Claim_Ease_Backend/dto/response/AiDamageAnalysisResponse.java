package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class AiDamageAnalysisResponse {
    private String mode; // LIVE_GEMINI or LOCAL_GROUNDED_FALLBACK
    private String modelUsed;
    private String damageSeverity; // MINOR, MODERATE, SEVERE, TOTAL_LOSS
    private String recommendation; // PROCEED_WITH_REPAIR, TOTAL_LOSS, FURTHER_INVESTIGATION, REJECT
    private String damagedParts;
    private BigDecimal estimatedMinRs;
    private BigDecimal estimatedMaxRs;
    private BigDecimal suggestedEstimateRs;
    private Boolean vehicleDrivable;
    private Boolean baselineComparisonPerformed;
    private Integer baselinePhotosCount;
    private Integer accidentPhotosCount;
    private Boolean preExistingDamageSuspected;
    private String preExistingDamageNotes;
    private Boolean vehicleMatchVerified;
    private String findingsSummary;
    private String confidence; // LOW, MEDIUM, HIGH
    private String groundingSource;
    private String pdpaComplianceNote;
    private List<String> redactedPiiFields;
}
