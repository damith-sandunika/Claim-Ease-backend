package lk.acpt.Claim_Ease_Backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lk.acpt.Claim_Ease_Backend.entity.enums.LineItemCategory;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SubmitEstimateRequest {

    @NotNull(message = "Estimated repair days is required")
    @Min(value = 1, message = "Estimated days must be at least 1")
    private Integer estimatedDays;

    private String notes;
    private String attachmentUrl;

    @NotEmpty(message = "At least one line item is required")
    @Valid
    private List<LineItemInput> lineItems;

    @Data
    public static class LineItemInput {
        @NotNull(message = "Category is required")
        private LineItemCategory category;

        @NotBlank(message = "Description is required")
        private String description;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.01", message = "Unit price must be positive")
        private BigDecimal unitPrice;
    }
}
