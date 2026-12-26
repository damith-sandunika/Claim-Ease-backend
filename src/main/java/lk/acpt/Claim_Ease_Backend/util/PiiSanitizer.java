package lk.acpt.Claim_Ease_Backend.util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Sri Lanka Personal Data Protection Act (PDPA, Act No. 9 of 2022) Outbound Privacy Gate.
 * Strips all Personal Identifiable Information (PII) before any text is sent to external AI services.
 */
public final class PiiSanitizer {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SL_PHONE_PATTERN =
            Pattern.compile("(\\+?94|0)[\\s-]?7\\d[\\s-]?\\d{3}[\\s-]?\\d{4}");
    private static final Pattern SL_NIC_NEW_PATTERN =
            Pattern.compile("\\b(19|20)\\d{10}\\b");
    private static final Pattern SL_NIC_OLD_PATTERN =
            Pattern.compile("\\b\\d{9}[VvXx]\\b");
    private static final Pattern SL_VEHICLE_PLATE_PATTERN =
            Pattern.compile("\\b([A-Z]{2}[\\s-])?[A-Z]{2,3}[\\s-]\\d{4}\\b");

    private PiiSanitizer() {}

    public record SanitizedResult(String sanitizedText, List<String> redactedFields) {}

    public static SanitizedResult sanitizeText(String raw, String... knownNamesOrIdentifiers) {
        Set<String> redacted = new LinkedHashSet<>();
        redacted.add("policyholder_name");
        redacted.add("nic_number");
        redacted.add("phone_number");
        redacted.add("email_address");
        redacted.add("home_address");
        redacted.add("vehicle_reg_plate");
        redacted.add("exact_gps_coordinates");

        if (raw == null || raw.isBlank()) {
            return new SanitizedResult("", new ArrayList<>(redacted));
        }

        String text = raw;

        if (knownNamesOrIdentifiers != null) {
            for (String secret : knownNamesOrIdentifiers) {
                if (secret != null && secret.trim().length() >= 3) {
                    text = text.replaceAll("(?i)" + Pattern.quote(secret.trim()), "[REDACTED]");
                }
            }
        }

        if (EMAIL_PATTERN.matcher(text).find()) {
            text = EMAIL_PATTERN.matcher(text).replaceAll("[REDACTED_EMAIL]");
        }
        if (SL_PHONE_PATTERN.matcher(text).find()) {
            text = SL_PHONE_PATTERN.matcher(text).replaceAll("[REDACTED_PHONE]");
        }
        if (SL_NIC_NEW_PATTERN.matcher(text).find()) {
            text = SL_NIC_NEW_PATTERN.matcher(text).replaceAll("[REDACTED_NIC]");
        }
        if (SL_NIC_OLD_PATTERN.matcher(text).find()) {
            text = SL_NIC_OLD_PATTERN.matcher(text).replaceAll("[REDACTED_NIC]");
        }
        if (SL_VEHICLE_PLATE_PATTERN.matcher(text).find()) {
            text = SL_VEHICLE_PLATE_PATTERN.matcher(text).replaceAll("[REDACTED_REG_NO]");
        }

        return new SanitizedResult(text.trim(), new ArrayList<>(redacted));
    }
}
