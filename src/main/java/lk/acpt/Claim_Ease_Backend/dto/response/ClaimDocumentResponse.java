package lk.acpt.Claim_Ease_Backend.dto.response;

import lk.acpt.Claim_Ease_Backend.entity.enums.DocumentCategory;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ClaimDocumentResponse {
    private Long id;
    private Long claimId;
    private Long uploadedById;
    private String uploadedByName;
    private DocumentCategory documentCategory;
    private String fileUrl;
    private String fileName;
    private String contentType;
    private Instant uploadedAt;
}
