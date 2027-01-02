package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Android-Rückfall für Skeletons: eine Uhrzeit bleibt eine Uhrzeit. */
class Chapter9IcuSkeletonTest {

    @Test
    void timeSkeletonFallsBackToATime() {
        LocalDateTime at = LocalDateTime.of(2027, 1, 2, 17, 45);
        String time = IcuPlatform.fallback("Hm").withLocale(Locale.GERMANY).format(at);
        assertTrue(time.contains("17:45") && !time.contains("2027"), time);
        assertTrue(IcuPlatform.fallback("yMd").withLocale(Locale.GERMANY).format(at).contains("2027"));
    }
}
