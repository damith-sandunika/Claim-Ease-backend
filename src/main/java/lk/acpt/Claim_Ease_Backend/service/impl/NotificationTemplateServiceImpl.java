package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.NotificationTemplateRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationLogResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationTemplateResponse;
import lk.acpt.Claim_Ease_Backend.entity.NotificationLog;
import lk.acpt.Claim_Ease_Backend.entity.NotificationTemplate;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.NotificationLogRepository;
import lk.acpt.Claim_Ease_Backend.repository.NotificationTemplateRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.NotificationTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationTemplateServiceImpl implements NotificationTemplateService {

    private final NotificationTemplateRepository templateRepository;
    private final NotificationLogRepository logRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationTemplateResponse> getAllTemplates() {
        return templateRepository.findAllByOrderByIdAsc().stream()
                .map(this::toTemplateResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationTemplateResponse getTemplateById(Long id) {
        NotificationTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification template not found"));
        return toTemplateResponse(t);
    }

    @Override
    @Transactional
    public NotificationTemplateResponse updateTemplate(Long id, NotificationTemplateRequest request, Long actorId) {
        NotificationTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification template not found"));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        t.setName(request.getName().trim());
        t.setDescription(request.getDescription());
        t.setSmsBody(request.getSmsBody().trim());
        t.setEmailSubject(request.getEmailSubject().trim());
        t.setEmailBody(request.getEmailBody().trim());
        if (request.getSmsEnabled() != null) t.setSmsEnabled(request.getSmsEnabled());
        if (request.getEmailEnabled() != null) t.setEmailEnabled(request.getEmailEnabled());

        NotificationTemplate saved = templateRepository.save(t);
        auditLogService.log("NOTIFICATION_TEMPLATE", saved.getId(), "TEMPLATE_UPDATED", actor,
                saved.getEventCode(), "SMS=" + saved.getSmsEnabled() + ", EMAIL=" + saved.getEmailEnabled(),
                "Updated notification template");

        return toTemplateResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getLogs(NotificationChannel channel) {
        List<NotificationLog> logs = (channel != null)
                ? logRepository.findTop200ByChannelOrderByCreatedAtDesc(channel)
                : logRepository.findTop200ByOrderByCreatedAtDesc();
        return logs.stream().map(this::toLogResponse).toList();
    }

    @Override
    public String render(String templateText, Map<String, String> vars) {
        if (templateText == null) return "";
        String result = templateText;
        if (vars != null) {
            for (Map.Entry<String, String> e : vars.entrySet()) {
                result = result.replace("{" + e.getKey() + "}", e.getValue() != null ? e.getValue() : "");
            }
        }
        return result;
    }

    private NotificationTemplateResponse toTemplateResponse(NotificationTemplate t) {
        return NotificationTemplateResponse.builder()
                .id(t.getId())
                .eventCode(t.getEventCode())
                .name(t.getName())
                .description(t.getDescription())
                .smsBody(t.getSmsBody())
                .emailSubject(t.getEmailSubject())
                .emailBody(t.getEmailBody())
                .smsEnabled(t.getSmsEnabled())
                .emailEnabled(t.getEmailEnabled())
                .updatedAt(t.getUpdatedAt())
                .build();
    }

    private NotificationLogResponse toLogResponse(NotificationLog l) {
        return NotificationLogResponse.builder()
                .id(l.getId())
                .channel(l.getChannel())
                .eventCode(l.getEventCode())
                .claimId(l.getClaimId())
                .claimNumber(l.getClaimNumber())
                .recipientName(l.getRecipientName())
                .recipientTarget(l.getRecipientTarget())
                .subject(l.getSubject())
                .message(l.getMessage())
                .status(l.getStatus())
                .providerResponse(l.getProviderResponse())
                .createdAt(l.getCreatedAt())
                .build();
    }
}
