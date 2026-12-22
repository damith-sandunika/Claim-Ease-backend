package lk.acpt.Claim_Ease_Backend.mapper;

import lk.acpt.Claim_Ease_Backend.dto.response.FinalBillResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.GarageEstimateResponse;
import lk.acpt.Claim_Ease_Backend.entity.EstimateLineItem;
import lk.acpt.Claim_Ease_Backend.entity.FinalBill;
import lk.acpt.Claim_Ease_Backend.entity.GarageEstimate;
import lk.acpt.Claim_Ease_Backend.entity.enums.LineItemCategory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class EstimateMapper {

    public GarageEstimateResponse toResponse(GarageEstimate e) {
        if (e == null) return null;

        Map<LineItemCategory, BigDecimal> categoryTotals = new EnumMap<>(LineItemCategory.class);
        List<GarageEstimateResponse.LineItemResponse> items = e.getLineItems().stream()
                .map(li -> {
                    categoryTotals.merge(li.getCategory(), li.getLineTotal(), BigDecimal::add);
                    return toLineItem(li);
                })
                .toList();

        return GarageEstimateResponse.builder()
                .id(e.getId())
                .claimId(e.getClaim().getId())
                .claimNumber(e.getClaim().getClaimNumber())
                .garageId(e.getGarage().getId())
                .garageName(e.getGarage().getName())
                .garageDistrict(e.getGarage().getDistrict())
                .status(e.getStatus())
                .totalAmount(e.getTotalAmount())
                .estimatedDays(e.getEstimatedDays())
                .notes(e.getNotes())
                .attachmentUrl(e.getAttachmentUrl())
                .requestedAt(e.getRequestedAt())
                .submittedAt(e.getSubmittedAt())
                .lineItems(items)
                .categoryTotals(categoryTotals)
                .build();
    }

    private GarageEstimateResponse.LineItemResponse toLineItem(EstimateLineItem li) {
        return GarageEstimateResponse.LineItemResponse.builder()
                .id(li.getId())
                .category(li.getCategory())
                .description(li.getDescription())
                .quantity(li.getQuantity())
                .unitPrice(li.getUnitPrice())
                .lineTotal(li.getLineTotal())
                .build();
    }

    public FinalBillResponse toFinalBillResponse(FinalBill bill) {
        if (bill == null) return null;
        return FinalBillResponse.builder()
                .id(bill.getId())
                .claimId(bill.getClaim().getId())
                .garageId(bill.getGarage().getId())
                .garageName(bill.getGarage().getName())
                .estimateId(bill.getEstimate().getId())
                .finalAmount(bill.getFinalAmount())
                .invoiceUrl(bill.getInvoiceUrl())
                .varianceNotes(bill.getVarianceNotes())
                .status(bill.getStatus())
                .submittedAt(bill.getSubmittedAt())
                .build();
    }
}
