package lk.acpt.Claim_Ease_Backend.service;

public interface EmailService {
    void sendEmailAsync(String to, String subject, String body);
}
