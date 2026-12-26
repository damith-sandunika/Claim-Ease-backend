package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDamageAnalysisResponse {
    private String mode; // LIVE_OPENAI, LIVE_GEMINI, or LOCAL_GROUNDED_FALLBACK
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

    // Visual Before-vs-After Comparison & Marked Damage Bounding Boxes
    private Map<String, String> beforePhotosByAngle;
    private Map<String, String> afterPhotosByAngle;
    private List<DamageMarker> damageMarkers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DamageMarker {
        private String angle;      // FRONT, REAR, LEFT, RIGHT
        private String label;      // e.g. "Cracked Front Bumper"
        private String severity;   // MINOR, MODERATE, SEVERE
        private Integer xPercent;  // 0..100 left offset
        private Integer yPercent;  // 0..100 top offset
        private Integer wPercent;  // 10..60 box width %
        private Integer hPercent;  // 10..50 box height %
        private BigDecimal estimatedPartCostRs;
    }
}
