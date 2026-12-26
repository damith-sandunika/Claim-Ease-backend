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
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final NotificationLogRepository logRepository;
    private final SystemSettingService settingService;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:noreply@claimease.lk}")
    private String fromAddress;

    @Value("${spring.mail.host:smtp.gmail.com}")
    private String defaultHost;

    @Value("${spring.mail.port:587}")
    private int defaultPort;

    @Value("${spring.mail.username:}")
    private String defaultUsername;

    @Value("${spring.mail.password:}")
    private String defaultPassword;

    @Override
    @Async("emailTaskExecutor")
    public void sendEmailAsync(User recipient, Claim claim, String eventCode, String subject, String body) {
        if (recipient == null || recipient.getEmail() == null || recipient.getEmail().isBlank()) {
            return;
        }
        String to = recipient.getEmail().trim();
        boolean activeMailEnabled = settingService.getBoolean("mail_enabled", mailEnabled);
        String activeHost = settingService.getString("mail_host", defaultHost);
        int activePort = settingService.getInt("mail_port", defaultPort);
        String activeUsername = settingService.getString("mail_username", defaultUsername);
        String activePassword = settingService.getString("mail_password", defaultPassword);
        String activeFrom = settingService.getString("mail_from", fromAddress);
        if (activeFrom == null || activeFrom.isBlank()) {
            activeFrom = activeUsername;
        }

        DispatchStatus status;
        String providerResponse;

        if (!activeMailEnabled) {
            status = DispatchStatus.MOCK_SENT;
            providerResponse = "Mock Email dispatch (enable mail_enabled in System Settings for live SMTP)";
            log.info("[Email MOCK] to={} | subject={}", to, subject);
        } else if (activeHost == null || activeHost.isBlank() || activeUsername == null || activeUsername.isBlank()
                || activePassword == null || activePassword.isBlank()) {
            status = DispatchStatus.SKIPPED;
            providerResponse = "SMTP Host, Username, or Password not configured in Admin -> Email (SMTP) Settings";
            log.warn("SMTP skipped: host/username/password missing");
        } else {
            try {
                JavaMailSenderImpl sender = new JavaMailSenderImpl();
                sender.setHost(activeHost.trim());
                sender.setPort(activePort);
                sender.setUsername(activeUsername.trim());
                sender.setPassword(activePassword.trim());

                Properties props = sender.getJavaMailProperties();
                props.put("mail.transport.protocol", "smtp");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.connectiontimeout", "10000");
                props.put("mail.smtp.timeout", "10000");
                props.put("mail.smtp.writetimeout", "10000");
                if (activePort == 465) {
                    props.put("mail.smtp.ssl.enable", "true");
                    props.put("mail.smtp.starttls.enable", "false");
                } else {
                    props.put("mail.smtp.starttls.enable", "true");
                    props.put("mail.smtp.starttls.required", "true");
                }

                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(activeFrom.trim());
                message.setTo(to);
                message.setSubject("[ClaimEase] " + subject);
                message.setText(body);
                sender.send(message);
                status = DispatchStatus.SENT;
                providerResponse = "SMTP accepted (" + activeHost.trim() + ":" + activePort + ")";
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
