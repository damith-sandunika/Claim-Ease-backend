package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.response.NotificationResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.Notification;
import lk.acpt.Claim_Ease_Backend.entity.NotificationTemplate;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationType;
import lk.acpt.Claim_Ease_Backend.event.ExternalNotificationEvent;
import lk.acpt.Claim_Ease_Backend.exception.ForbiddenException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.NotificationRepository;
import lk.acpt.Claim_Ease_Backend.repository.NotificationTemplateRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.NotificationService;
import lk.acpt.Claim_Ease_Backend.service.NotificationTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final NotificationTemplateService templateService;
    private final UserRepository userRepository;
    private final ExpoPushService expoPushService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public void notifyUser(User recipient, Claim claim, String title, String message, NotificationType type, boolean sendExternal) {
        notifyUser(recipient, claim, resolveEventCode(claim, type), title, message, type, sendExternal);
    }

    @Override
    @Transactional
    public void notifyUser(User recipient, Claim claim, String explicitEventCode, String title, String message, NotificationType type, boolean sendExternal) {
        if (recipient == null) return;
        Notification notification = Notification.builder()
                .user(recipient)
                .claim(claim)
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .emailSent(sendExternal)
                .build();
        notificationRepository.save(notification);

        if (recipient.getExpoPushToken() != null && !recipient.getExpoPushToken().isBlank()) {
            expoPushService.sendPushAsync(
                    recipient.getExpoPushToken(),
                    title,
                    message,
                    claim != null ? claim.getId() : null
            );
        }

        if (sendExternal) {
            String eventCode = (explicitEventCode != null && !explicitEventCode.isBlank())
                    ? explicitEventCode.trim().toUpperCase()
                    : resolveEventCode(claim, type);
            Optional<NotificationTemplate> tplOpt = templateRepository.findByEventCodeIgnoreCase(eventCode);

            Map<String, String> vars = buildVars(recipient, claim, message);
            if (tplOpt.isPresent()) {
                NotificationTemplate tpl = tplOpt.get();
                boolean sendEmail = Boolean.TRUE.equals(tpl.getEmailEnabled());
                boolean sendSms = Boolean.TRUE.equals(tpl.getSmsEnabled());
                if (sendEmail || sendSms) {
                    eventPublisher.publishEvent(ExternalNotificationEvent.builder()
                            .recipient(recipient)
                            .claim(claim)
                            .eventCode(eventCode)
                            .sendEmail(sendEmail)
                            .emailSubject(sendEmail ? templateService.render(tpl.getEmailSubject(), vars) : null)
                            .emailBody(sendEmail ? templateService.render(tpl.getEmailBody(), vars) : null)
                            .sendSms(sendSms)
                            .smsBody(sendSms ? templateService.render(tpl.getSmsBody(), vars) : null)
                            .build());
                }
            } else {
                eventPublisher.publishEvent(ExternalNotificationEvent.builder()
                        .recipient(recipient)
                        .claim(claim)
                        .eventCode(eventCode)
                        .sendEmail(true)
                        .emailSubject(title)
                        .emailBody(message)
                        .sendSms(true)
                        .smsBody(title + " - " + message)
                        .build());
            }
        }
    }

    private String resolveEventCode(Claim claim, NotificationType type) {
        if (type == NotificationType.PAYMENT) return "PAYMENT_RECORDED";
        if (type == NotificationType.SUSPICIOUS_FLAG) return "SUSPICIOUS_FLAGGED";
        if (type == NotificationType.ASSIGNMENT) return "ASSESSOR_ASSIGNED";
        if (claim != null) {
            return switch (claim.getStatus()) {
                case REPORTED, ASSESSOR_ASSIGNED -> "CLAIM_SUBMITTED";
                case ASSESSMENT_SUBMITTED -> "ASSESSMENT_SUBMITTED";
                case ESTIMATES_REQUESTED -> "ESTIMATE_REQUESTED";
                case APPROVED -> "CLAIM_APPROVED";
                case REJECTED -> "CLAIM_REJECTED";
                case PAID -> "PAYMENT_RECORDED";
                default -> "CLAIM_STATUS_UPDATE";
            };
        }
        return type.name();
    }

    private Map<String, String> buildVars(User recipient, Claim claim, String fallbackMessage) {
        Map<String, String> vars = new HashMap<>();
        vars.put("customer_name", recipient.getFullName());
        vars.put("claim_number", claim != null ? claim.getClaimNumber() : "");
        vars.put("vehicle_reg", claim != null && claim.getPolicy() != null ? claim.getPolicy().getVehicleRegNo() : "");
        vars.put("status", claim != null ? claim.getStatus().name() : "");
        String amountStr = "";
        if (claim != null) {
            if (claim.getApprovedAmount() != null) {
                amountStr = "Rs. " + claim.getApprovedAmount();
            } else if (claim.getRecommendedAmount() != null) {
                amountStr = "Rs. " + claim.getRecommendedAmount();
            }
        }
        vars.put("amount", amountStr);
        vars.put("reason", claim != null && claim.getRejectionReason() != null ? claim.getRejectionReason() : fallbackMessage);
        vars.put("message", fallbackMessage != null ? fallbackMessage : "");
        vars.put("assessor_name", claim != null && claim.getAssignedAssessor() != null ? claim.getAssignedAssessor().getUser().getFullName() : "");
        vars.put("district", claim != null ? claim.getDistrict() : "");
        return vars;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> NotificationResponse.builder()
                        .id(n.getId())
                        .claimId(n.getClaim() != null ? n.getClaim().getId() : null)
                        .claimNumber(n.getClaim() != null ? n.getClaim().getClaimNumber() : null)
                        .vehicleImageUrl(resolveClaimImage(n.getClaim()))
                        .title(n.getTitle())
                        .message(n.getMessage())
                        .type(n.getType())
                        .isRead(n.getIsRead())
                        .emailSent(n.getEmailSent())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
    }

    private String resolveClaimImage(Claim claim) {
        if (claim == null || claim.getPolicy() == null) return null;
        String raw = claim.getPolicy().getVehiclePhotoUrls();
        if (raw == null || raw.isBlank()) return null;
        for (String line : raw.split("\\r?\\n")) {
            String t = line.trim();
            if (t.isBlank()) continue;
            return t.contains("|") ? t.substring(t.indexOf('|') + 1).trim() : t;
        }
        return null;
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Cannot modify another user's notification");
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(list);
    }

    @Override
    @Transactional
    public void registerPushToken(Long userId, String token) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setExpoPushToken(token != null && !token.isBlank() ? token.trim() : null);
        userRepository.save(user);
    }
}
