package lk.acpt.Claim_Ease_Backend.event;

import lk.acpt.Claim_Ease_Backend.service.EmailService;
import lk.acpt.Claim_Ease_Backend.service.SmsGoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Guarantees external SMSGo and SMTP emails are ONLY dispatched after
 * the database transaction commits successfully (prevents false alerts on rollback).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalNotificationEventListener {

    private final EmailService emailService;
    private final SmsGoService smsGoService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onExternalNotification(ExternalNotificationEvent event) {
        try {
            if (event.isSendEmail()) {
                emailService.sendEmailAsync(
                        event.getRecipient(), event.getClaim(),
                        event.getEventCode(), event.getEmailSubject(), event.getEmailBody()
                );
            }
            if (event.isSendSms()) {
                smsGoService.sendSmsAsync(
                        event.getRecipient(), event.getClaim(),
                        event.getEventCode(), event.getSmsBody()
                );
            }
        } catch (Exception ex) {
            log.error("Failed to dispatch post-commit external notification for event={}", event.getEventCode(), ex);
        }
    }
}
