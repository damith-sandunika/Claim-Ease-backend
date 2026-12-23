package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.UpdateDocumentLayoutRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.DocumentLayoutResponse;
import lk.acpt.Claim_Ease_Backend.entity.DocumentLayout;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.DocumentLayoutRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.DocumentLayoutService;
import lk.acpt.Claim_Ease_Backend.util.DocumentLayoutDefaults;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentLayoutServiceImpl implements DocumentLayoutService {

    private final DocumentLayoutRepository layoutRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<DocumentLayoutResponse> getAllLayouts() {
        return layoutRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentLayoutResponse getByCode(String layoutCode) {
        DocumentLayout layout = layoutRepository.findByLayoutCode(layoutCode.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Document layout not found: " + layoutCode));
        return toResponse(layout);
    }

    @Override
    @Transactional
    public DocumentLayoutResponse updateLayout(String layoutCode, UpdateDocumentLayoutRequest request, Long actorId) {
        DocumentLayout layout = layoutRepository.findByLayoutCode(layoutCode.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Document layout not found: " + layoutCode));

        layout.setName(request.getName().trim());
        if (request.getDescription() != null) layout.setDescription(request.getDescription().trim());
        if (request.getStageLabel() != null) layout.setStageLabel(request.getStageLabel().trim());
        if (request.getPageSize() != null) layout.setPageSize(request.getPageSize().trim());
        if (request.getAccentColor() != null) layout.setAccentColor(request.getAccentColor().trim());
        if (request.getShowLogo() != null) layout.setShowLogo(request.getShowLogo());
        if (request.getShowBorder() != null) layout.setShowBorder(request.getShowBorder());
        if (request.getFooterText() != null) layout.setFooterText(request.getFooterText());
        layout.setBlocksJson(request.getBlocksJson());
        if (request.getIsActive() != null) layout.setIsActive(request.getIsActive());

        DocumentLayout saved = layoutRepository.save(layout);
        User actor = userRepository.findById(actorId).orElse(null);
        auditLogService.log("DOCUMENT_LAYOUT", saved.getId(), "UPDATED", actor,
                null, saved.getLayoutCode(), "Customized printable document layout: " + saved.getLayoutCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DocumentLayoutResponse resetToDefault(String layoutCode, Long actorId) {
        DocumentLayout layout = layoutRepository.findByLayoutCode(layoutCode.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Document layout not found: " + layoutCode));

        DocumentLayout def = DocumentLayoutDefaults.findByCode(layoutCode)
                .orElseThrow(() -> new ResourceNotFoundException("No default template found for: " + layoutCode));

        layout.setName(def.getName());
        layout.setDescription(def.getDescription());
        layout.setStageLabel(def.getStageLabel());
        layout.setPageSize(def.getPageSize());
        layout.setAccentColor(def.getAccentColor());
        layout.setShowLogo(def.getShowLogo());
        layout.setShowBorder(def.getShowBorder());
        layout.setFooterText(def.getFooterText());
        layout.setBlocksJson(def.getBlocksJson());
        layout.setIsActive(true);

        DocumentLayout saved = layoutRepository.save(layout);
        User actor = userRepository.findById(actorId).orElse(null);
        auditLogService.log("DOCUMENT_LAYOUT", saved.getId(), "RESET_DEFAULT", actor,
                null, saved.getLayoutCode(), "Reset printable document layout to default: " + saved.getLayoutCode());
        return toResponse(saved);
    }

    private DocumentLayoutResponse toResponse(DocumentLayout l) {
        return DocumentLayoutResponse.builder()
                .id(l.getId())
                .layoutCode(l.getLayoutCode())
                .name(l.getName())
                .description(l.getDescription())
                .category(l.getCategory())
                .stageLabel(l.getStageLabel())
                .pageSize(l.getPageSize())
                .accentColor(l.getAccentColor())
                .showLogo(l.getShowLogo())
                .showBorder(l.getShowBorder())
                .footerText(l.getFooterText())
                .blocksJson(l.getBlocksJson())
                .isActive(l.getIsActive())
                .updatedAt(l.getUpdatedAt())
                .build();
    }
}
