package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Privacy-Filter für Log- und Titeltexte während Übertragungen {@code #1385}. */
class PrivacyFilterTest {

    @Test
    void homePathsOfAllPlatformsBecomeWorkspace() {
        PrivacyFilter mac = new PrivacyFilter("/Users/swfd");
        mac.setEnabled(true);
        assertEquals("open <workspace>/IdeaProjects/KAGAYAKI/x.vjava",
                mac.apply("open /Users/swfd/IdeaProjects/KAGAYAKI/x.vjava"));

        PrivacyFilter other = new PrivacyFilter(null);
        other.setEnabled(true);
        assertEquals("<workspace>/project/a.vjava", other.apply("/home/alice/project/a.vjava"));
        assertEquals("<workspace>\\proj\\a.vjava", other.apply("C:\\Users\\bob\\proj\\a.vjava"));
    }

    @Test
    void secretsAndSpoilerLabelsAreMasked() {
        PrivacyFilter filter = new PrivacyFilter(null);
        filter.setEnabled(true);
        assertEquals("token=<redacted> password: <redacted>", filter.apply("token=abc123 password: hunter2"));
        assertEquals("ende @spoiler <spoiler>", filter.apply("ende @spoiler ending_b"));
    }

    @Test
    void disabledFilterReturnsOriginalText() {
        PrivacyFilter filter = new PrivacyFilter("/Users/swfd");
        String raw = "/Users/swfd/a token=zz @spoiler x";
        assertEquals(raw, filter.apply(raw));
        assertFalse(filter.isEnabled());
        assertEquals(null, filter.apply(null));
    }

    @Test
    void loggerOutputIsMaskedIncludingExceptionTextAndRestoredWhenOff() {
        PrivacyFilter filter = new PrivacyFilter("/Users/swfd");
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);
        logger.setMessageFilter(filter::apply);

        filter.setEnabled(true);
        logger.info("Pfad /Users/swfd/IdeaProjects/x");
        logger.error("Laden", "Ladefehler", new IllegalStateException("datei /Users/swfd/a token=zz"));
        List<String> masked = logger.getRecentEntries(10).stream().map(EngineLogger.LogEntry::message).toList();
        assertEquals("Pfad <workspace>/IdeaProjects/x", masked.get(0));
        assertTrue(masked.get(1).contains("IllegalStateException: datei <workspace>/a token=<redacted>"),
                masked.get(1));
        assertFalse(String.join("\n", masked).contains("/Users/swfd"), "kein Home-Pfad im Log");

        filter.setEnabled(false);
        logger.info("Pfad /Users/swfd/y");
        assertEquals("Pfad /Users/swfd/y", logger.getRecentEntries(10).get(2).message());
    }
}
