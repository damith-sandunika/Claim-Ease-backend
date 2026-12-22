package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.EstimateStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.LineItemCategory;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class GarageEstimateResponse {
    private Long id;
    private Long claimId;
    private String claimNumber;
    private Long garageId;
    private String garageName;
    private String garageDistrict;
    private EstimateStatus status;
    private BigDecimal totalAmount;
    private Integer estimatedDays;
    private String notes;
    private String attachmentUrl;
    private Instant requestedAt;
    private Instant submittedAt;
    private List<LineItemResponse> lineItems;
    private Map<LineItemCategory, BigDecimal> categoryTotals;

    @Data
    @Builder
    public static class LineItemResponse {
        private Long id;
        private LineItemCategory category;
        private String description;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
    }
}
