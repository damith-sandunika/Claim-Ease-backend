package lk.acpt.Claim_Ease_Backend.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
public class ExpoPushService {

    private static final String EXPO_PUSH_URL = "https://exp.host/--/api/v2/push/send";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Async("emailTaskExecutor")
    public void sendPushAsync(String expoPushToken, String title, String body, Long claimId) {
        if (expoPushToken == null || expoPushToken.isBlank()) return;
        String token = expoPushToken.trim();
        if (!token.startsWith("ExponentPushToken[") && !token.startsWith("ExpoPushToken[")) {
            return;
        }
        try {
            String dataJson = claimId != null ? "{\"claimId\":" + claimId + "}" : "{}";
            String payload = "{\"to\":\"" + escapeJson(token)
                    + "\",\"title\":\"" + escapeJson(title)
                    + "\",\"body\":\"" + escapeJson(body)
                    + "\",\"sound\":\"default\""
                    + ",\"priority\":\"high\""
                    + ",\"channelId\":\"claimease-alerts\""
                    + ",\"data\":" + dataJson + "}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(EXPO_PUSH_URL))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("[ExpoPush] status={} token={}...", response.statusCode(),
                    token.substring(0, Math.min(26, token.length())));
        } catch (Exception ex) {
            log.warn("[ExpoPush] Failed to send push notification: {}", ex.getMessage());
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
