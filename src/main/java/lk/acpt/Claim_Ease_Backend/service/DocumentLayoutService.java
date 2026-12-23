package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.UpdateDocumentLayoutRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.DocumentLayoutResponse;

import java.util.List;

public interface DocumentLayoutService {
    List<DocumentLayoutResponse> getAllLayouts();
    DocumentLayoutResponse getByCode(String layoutCode);
    DocumentLayoutResponse updateLayout(String layoutCode, UpdateDocumentLayoutRequest request, Long actorId);
    DocumentLayoutResponse resetToDefault(String layoutCode, Long actorId);
}
