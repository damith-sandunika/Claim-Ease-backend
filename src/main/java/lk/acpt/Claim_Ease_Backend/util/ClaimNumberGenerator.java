package lk.acpt.Claim_Ease_Backend.util;

import java.time.Year;
import java.util.concurrent.ThreadLocalRandom;

public final class ClaimNumberGenerator {

    private ClaimNumberGenerator() {
    }

    public static String generate() {
        int year = Year.now().getValue();
        int random = ThreadLocalRandom.current().nextInt(10000, 99999);
        return String.format("CLM-%d-%d", year, random);
    }
}
