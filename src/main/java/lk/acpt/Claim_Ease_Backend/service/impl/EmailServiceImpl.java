package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.NotificationLog;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.DispatchStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lk.acpt.Claim_Ease_Backend.repository.NotificationLogRepository;
import lk.acpt.Claim_Ease_Backend.service.EmailService;
import lk.acpt.Claim_Ease_Backend.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final NotificationLogRepository logRepository;
    private final SystemSettingService settingService;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:noreply@claimease.lk}")
    private String fromAddress;

    @Override
    @Async("emailTaskExecutor")
    public void sendEmailAsync(User recipient, Claim claim, String eventCode, String subject, String body) {
        if (recipient == null || recipient.getEmail() == null || recipient.getEmail().isBlank()) {
            return;
        }
        String to = recipient.getEmail().trim();
        boolean activeMailEnabled = settingService.getBoolean("mail_enabled", mailEnabled);
        String activeFrom = settingService.getString("mail_from", fromAddress);
        DispatchStatus status;
        String providerResponse;

        if (!activeMailEnabled) {
            status = DispatchStatus.MOCK_SENT;
            providerResponse = "Mock Email dispatch (enable mail_enabled in System Settings for live SMTP)";
            log.info("[Email MOCK] to={} | subject={}", to, subject);
        } else {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(activeFrom);
                message.setTo(to);
                message.setSubject("[ClaimEase] " + subject);
                message.setText(body);
                mailSender.send(message);
                status = DispatchStatus.SENT;
                providerResponse = "SMTP accepted";
                log.info("Email sent to={} | subject={}", to, subject);
            } catch (Exception ex) {
                status = DispatchStatus.FAILED;
                providerResponse = "SMTP error: " + ex.getMessage();
                log.warn("Failed to send email to={}: {}", to, ex.getMessage());
            }
        }

        logRepository.save(NotificationLog.builder()
                .channel(NotificationChannel.EMAIL)
                .eventCode(eventCode)
                .claimId(claim != null ? claim.getId() : null)
                .claimNumber(claim != null ? claim.getClaimNumber() : null)
                .recipientName(recipient.getFullName())
                .recipientTarget(to)
                .subject(subject)
                .message(body)
                .status(status)
                .providerResponse(providerResponse)
                .build());
    }
}
