package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.NotificationLog;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.entity.enums.DispatchStatus;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import lk.acpt.Claim_Ease_Backend.repository.NotificationLogRepository;
import lk.acpt.Claim_Ease_Backend.service.SmsGoService;
import lk.acpt.Claim_Ease_Backend.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmsGoServiceImpl implements SmsGoService {

    private final NotificationLogRepository logRepository;
    private final SystemSettingService settingService;

    @Value("${app.sms.gateway:mock}")
    private String gateway;

    @Value("${app.sms.api-url:https://api.smsgo.lk/api/v1/sms/send}")
    private String apiUrl;

    @Value("${app.sms.api-key:}")
    private String apiKey;

    @Value("${app.sms.mask:ClaimEase}")
    private String mask;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    @Async("emailTaskExecutor")
    public void sendSmsAsync(User recipient, Claim claim, String eventCode, String message) {
        if (recipient == null || recipient.getPhone() == null || recipient.getPhone().isBlank()) {
            return;
        }
        String phone = normalizeSriLankaPhone(recipient.getPhone());
        String activeGateway = settingService.getString("sms_gateway", gateway);
        String activeApiUrl = settingService.getString("smsgo_api_url", apiUrl);
        String activeApiKey = settingService.getString("smsgo_api_key", apiKey);
        String activeMask = settingService.getString("smsgo_mask", mask);
        if (activeApiUrl != null) activeApiUrl = activeApiUrl.trim();
        if (activeApiKey != null) activeApiKey = activeApiKey.trim();
        if (activeMask != null) activeMask = activeMask.trim();

        DispatchStatus status;
        String providerResponse;

        if ("mock".equalsIgnoreCase(activeGateway)) {
            status = DispatchStatus.MOCK_SENT;
            providerResponse = "Mock SMSGo dispatch (switch sms_gateway to 'smsgo' in System Settings for live SMS)";
            log.info("[SMSGo MOCK] to={} | event={} | msg={}", phone, eventCode, message);
        } else if (activeApiUrl == null || activeApiUrl.isBlank() || activeApiKey == null || activeApiKey.isBlank()) {
            status = DispatchStatus.SKIPPED;
            providerResponse = "SMSGo API URL or X-API-Key not configured in System Settings";
            log.warn("SMSGo skipped: API URL or API Key missing");
        } else {
            try {
                // Exact SMSGo specification from laundry-zone: POST with X-API-Key header & {mask, to, message}
                String payload = "{\"mask\":\"" + escapeJson(activeMask)
                        + "\",\"to\":\"" + escapeJson(phone)
                        + "\",\"message\":\"" + escapeJson(message) + "\"}";

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(activeApiUrl))
                        .timeout(Duration.ofSeconds(10))
                        .header("Content-Type", "application/json")
                        .header("X-API-Key", activeApiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    status = DispatchStatus.SENT;
                } else {
                    status = DispatchStatus.FAILED;
                }
                providerResponse = "HTTP " + response.statusCode() + ": " + response.body();
                log.info("[SMSGo] status={} phone={} http={}", status, phone, response.statusCode());
            } catch (Exception ex) {
                status = DispatchStatus.FAILED;
                providerResponse = "Error: " + ex.getMessage();
                log.error("[SMSGo] Failed to send SMS to {}: {}", phone, ex.getMessage());
            }
        }

        logRepository.save(NotificationLog.builder()
                .channel(NotificationChannel.SMS)
                .eventCode(eventCode)
                .claimId(claim != null ? claim.getId() : null)
                .claimNumber(claim != null ? claim.getClaimNumber() : null)
                .recipientName(recipient.getFullName())
                .recipientTarget(phone)
                .subject("SMS Alert (" + activeMask + ")")
                .message(message)
                .status(status)
                .providerResponse(providerResponse)
                .build());
    }

    private String normalizeSriLankaPhone(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.startsWith("0") && digits.length() == 10) {
            return "94" + digits.substring(1);
        }
        return digits;
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
