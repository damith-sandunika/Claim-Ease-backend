package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.response.NotificationResponse;
import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationType;

import java.util.List;

public interface NotificationService {
    void notifyUser(User recipient, Claim claim, String title, String message, NotificationType type, boolean sendEmail);
    void notifyUser(User recipient, Claim claim, String eventCode, String title, String message, NotificationType type, boolean sendEmail);
    List<NotificationResponse> getUserNotifications(Long userId);
    long getUnreadCount(Long userId);
    void markAsRead(Long notificationId, Long userId);
    void markAllAsRead(Long userId);
    void registerPushToken(Long userId, String token);
}
