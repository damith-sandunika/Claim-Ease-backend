package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.NotificationTemplateRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationLogResponse;
import lk.acpt.Claim_Ease_Backend.dto.response.NotificationTemplateResponse;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;

import java.util.List;
import java.util.Map;

public interface NotificationTemplateService {
    List<NotificationTemplateResponse> getAllTemplates();
    NotificationTemplateResponse getTemplateById(Long id);
    NotificationTemplateResponse updateTemplate(Long id, NotificationTemplateRequest request, Long actorId);
    List<NotificationLogResponse> getLogs(NotificationChannel channel);
    String render(String templateText, Map<String, String> vars);
}
