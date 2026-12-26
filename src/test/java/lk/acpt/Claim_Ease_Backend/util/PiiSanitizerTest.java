package lk.acpt.Claim_Ease_Backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PiiSanitizerTest {

    @Test
    void redactsSriLankanNicPhoneEmailPlateAndKnownNames() {
        String raw = "Kamal Fernando (NIC 199212345678 / old 921234567V) called from +94771234567 "
                + "and emailed kamal@example.com regarding vehicle WP CAB-1234 near Galle Road.";

        PiiSanitizer.SanitizedResult res = PiiSanitizer.sanitizeText(raw, "Kamal Fernando", "WP CAB-1234");
        String out = res.sanitizedText();

        assertFalse(out.contains("Kamal Fernando"), "Known name must be redacted");
        assertFalse(out.contains("199212345678"), "12-digit NIC must be redacted");
        assertFalse(out.contains("921234567V"), "Old 9-digit V NIC must be redacted");
        assertFalse(out.contains("+94771234567"), "Phone number must be redacted");
        assertFalse(out.contains("kamal@example.com"), "Email must be redacted");
        assertFalse(out.contains("WP CAB-1234"), "Vehicle plate must be redacted");
        assertTrue(out.contains("Galle Road"), "Non-PII incident context should be preserved");
        assertFalse(res.redactedFields().isEmpty());
    }

    @Test
    void handlesBlankAndNullGracefully() {
        PiiSanitizer.SanitizedResult res = PiiSanitizer.sanitizeText(null);
        assertEquals("", res.sanitizedText());
        assertTrue(res.redactedFields().contains("nic_number"));
    }
}
