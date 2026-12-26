package lk.acpt.Claim_Ease_Backend.util;

import java.util.Collection;

public final class ClaimNumberGenerator {

    private ClaimNumberGenerator() {
    }

    /**
     * Generates clean sequential codes starting from 1: e.g. POL-1, POL-2, CLM-1, EMP-1.
     */
    public static String nextCode(String prefix, Collection<String> existingCodes) {
        int max = 0;
        String upperPrefix = prefix.toUpperCase();
        if (existingCodes != null) {
            for (String code : existingCodes) {
                if (code == null) continue;
                String trimmed = code.trim().toUpperCase();
                if (trimmed.startsWith(upperPrefix)) {
                    String suffix = trimmed.substring(upperPrefix.length());
                    // Only count clean sequential integers like POL-1, POL-2 (ignore legacy POL-2026-100001)
                    if (suffix.matches("\\d+")) {
                        try {
                            int num = Integer.parseInt(suffix);
                            if (num > max) max = num;
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return upperPrefix + (max + 1);
    }
}
