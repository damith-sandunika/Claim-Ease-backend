package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.dto.request.UpdateSystemSettingsRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.SystemSettingResponse;

import java.util.List;
import java.util.Map;

public interface SystemSettingService {
    List<SystemSettingResponse> getAllSettings();
    Map<String, String> getPublicBranding();
    List<SystemSettingResponse> updateSettings(UpdateSystemSettingsRequest request, Long actorId);
    String getString(String key, String defaultValue);
    int getInt(String key, int defaultValue);
    double getDouble(String key, double defaultValue);
    boolean getBoolean(String key, boolean defaultValue);
}
