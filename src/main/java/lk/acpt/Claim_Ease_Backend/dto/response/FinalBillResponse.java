package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.FinalBillStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class FinalBillResponse {
    private Long id;
    private Long claimId;
    private Long garageId;
    private String garageName;
    private Long estimateId;
    private BigDecimal finalAmount;
    private String invoiceUrl;
    private String varianceNotes;
    private FinalBillStatus status;
    private Instant submittedAt;
}
