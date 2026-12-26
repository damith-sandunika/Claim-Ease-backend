package lk.acpt.Claim_Ease_Backend.config;

import lk.acpt.Claim_Ease_Backend.repository.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final PasswordResetTokenRepository resetTokenRepository;

    /**
     * Nightly 03:00 AM cleanup of expired OTP tokens older than 24 hours.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpiredOtpTokens() {
        long deleted = resetTokenRepository.deleteByExpiresAtBefore(Instant.now().minus(24, ChronoUnit.HOURS));
        if (deleted > 0) {
            log.info("Purged {} expired password reset OTP token(s)", deleted);
        }
    }
}
