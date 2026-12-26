package lk.acpt.Claim_Ease_Backend.service.impl;

import lk.acpt.Claim_Ease_Backend.dto.request.UpdateSystemSettingsRequest;
import lk.acpt.Claim_Ease_Backend.dto.response.SystemSettingResponse;
import lk.acpt.Claim_Ease_Backend.entity.SystemSetting;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lk.acpt.Claim_Ease_Backend.exception.ResourceNotFoundException;
import lk.acpt.Claim_Ease_Backend.repository.SystemSettingRepository;
import lk.acpt.Claim_Ease_Backend.repository.UserRepository;
import lk.acpt.Claim_Ease_Backend.service.AuditLogService;
import lk.acpt.Claim_Ease_Backend.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SystemSettingServiceImpl implements SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<SystemSettingResponse> getAllSettings() {
        return settingRepository.findAllByOrderByCategoryAscIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getPublicBranding() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("company_name", getString("company_name", "ClaimEase Insurance"));
        map.put("company_tagline", getString("company_tagline", "Sri Lanka Vehicle Insurance Claims"));
        map.put("support_hotline", getString("support_hotline", "+94 11 200 0000"));
        map.put("support_email", getString("support_email", "support@claimease.lk"));
        map.put("currency_prefix", getString("currency_prefix", "Rs."));
        return map;
    }

    @Override
    @Transactional
    public List<SystemSettingResponse> updateSettings(UpdateSystemSettingsRequest request, Long actorId) {
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        int changed = 0;
        for (Map.Entry<String, String> entry : request.getSettings().entrySet()) {
            String key = entry.getKey();
            String newVal = entry.getValue() != null ? entry.getValue().trim() : "";

            SystemSetting setting = settingRepository.findBySettingKey(key).orElse(null);
            if (setting == null) continue;

            // If a secret field was left unchanged as masked placeholder, skip overwriting
            if (Boolean.TRUE.equals(setting.getIsSecret()) && "********".equals(newVal)) {
                continue;
            }

            String oldVal = setting.getSettingValue();
            if (!newVal.equals(oldVal)) {
                setting.setSettingValue(newVal);
                settingRepository.save(setting);
                changed++;
            }
        }

        if (changed > 0) {
            auditLogService.log("SYSTEM_SETTING", 0L, "SETTINGS_UPDATED", actor, null,
                    changed + " setting(s) updated", "Updated via Admin System Settings");
        }
        return getAllSettings();
    }

    @Override
    @Transactional(readOnly = true)
    public String getString(String key, String defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .filter(v -> v != null && !v.isBlank())
                .orElse(defaultValue);
    }

    @Override
    @Transactional(readOnly = true)
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public double getDouble(String key, double defaultValue) {
        try {
            return Double.parseDouble(getString(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getString(key, String.valueOf(defaultValue)));
    }

    private SystemSettingResponse toResponse(SystemSetting s) {
        String val = s.getSettingValue();
        if (Boolean.TRUE.equals(s.getIsSecret()) && val != null && !val.isBlank()) {
            val = "********";
        }
        return SystemSettingResponse.builder()
                .id(s.getId())
                .settingKey(s.getSettingKey())
                .settingValue(val != null ? val : "")
                .category(s.getCategory())
                .label(s.getLabel())
                .description(s.getDescription())
                .isSecret(s.getIsSecret())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
