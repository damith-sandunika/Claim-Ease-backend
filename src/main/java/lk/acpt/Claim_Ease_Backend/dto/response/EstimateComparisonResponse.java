package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class EstimateComparisonResponse {
    private Long claimId;
    private String claimNumber;
    private BigDecimal policyCoverAmount;
    private BigDecimal policyExcessAmount;
    private BigDecimal assessorEstimate;
    private BigDecimal lowestQuote;
    private BigDecimal highestQuote;
    private Long lowestEstimateId;
    private List<GarageEstimateResponse> estimates;
}
