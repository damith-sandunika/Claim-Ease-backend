package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.response.NotificationResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.Notification;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationType;
import lk.acpt.Claim_Ease_Backend.exception.ForbiddenException;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.NotificationRepository;
import lk.acpt.Claim_Ease_Backend.service.EmailService;
import lk.acpt.Claim_Ease_Backend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public void notifyUser(User recipient, Claim claim, String title, String message, NotificationType type, boolean sendEmail) {
        if (recipient == null) return;
        Notification notification = Notification.builder()
                .user(recipient)
                .claim(claim)
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .emailSent(sendEmail)
                .build();
        notificationRepository.save(notification);

        if (sendEmail && recipient.getEmail() != null) {
            emailService.sendEmailAsync(recipient.getEmail(), title, message);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> NotificationResponse.builder()
                        .id(n.getId())
                        .claimId(n.getClaim() != null ? n.getClaim().getId() : null)
                        .claimNumber(n.getClaim() != null ? n.getClaim().getClaimNumber() : null)
                        .title(n.getTitle())
                        .message(n.getMessage())
                        .type(n.getType())
                        .isRead(n.getIsRead())
                        .emailSent(n.getEmailSent())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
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
}
