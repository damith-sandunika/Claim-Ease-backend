package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class AiQuoteAuditResponse {
    private String mode;
    private String modelUsed;
    private String fairnessSummary;
    private String recommendedGarageName;
    private Long recommendedEstimateId;
    private BigDecimal recommendedPayoutRs;
    private List<String> flaggedLineItems;
    private String groundingSource;
    private String pdpaComplianceNote;
    private List<String> redactedPiiFields;
}
