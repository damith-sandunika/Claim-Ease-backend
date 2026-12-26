package lk.acpt.Claim_Ease_Backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
public class GarageDetailResponse {
    private Long id;
    private Long userId;
    private String name;
    private String registrationNo;
    private String district;
    private String address;
    private Double latitude;
    private Double longitude;
    private String contactPhone;
    private String email;
    private Boolean isApproved;
    private Boolean accountActive;
    private Instant createdAt;

    private int totalEstimateRequests;
    private int awardedJobsCount;
    private int completedBillsCount;
    private BigDecimal totalBilledAmount;

    private List<GarageEstimateResponse> estimates;
    private List<FinalBillResponse> finalBills;
}
