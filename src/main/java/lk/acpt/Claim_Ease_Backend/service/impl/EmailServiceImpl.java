package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.service.EmailService;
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

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:noreply@claimease.lk}")
    private String fromAddress;

    @Override
    @Async("emailTaskExecutor")
    public void sendEmailAsync(String to, String subject, String body) {
        if (!mailEnabled) {
            log.info("[Email Disabled] Would send to={} | subject={}", to, subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject("[ClaimEase] " + subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to={} | subject={}", to, subject);
        } catch (Exception ex) {
            log.warn("Failed to send email to={}: {}", to, ex.getMessage());
        }
    }
}
