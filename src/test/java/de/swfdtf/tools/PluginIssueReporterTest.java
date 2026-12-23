package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link PluginIssueReporter} ({@code #5397}): Der Bericht enthält keine Quelltexte ohne
 * ausdrückliche Zustimmung.
 */
class PluginIssueReporterTest {

    private static final String SECRET_SOURCE = "say \"GEHEIMER_QUELLTEXT\"";
    private static final String HOME = "/Users/tester";

    @Test
    void reportContainsNoSourceWithoutConsent() {
        PluginIssueReporter.Input input = input(List.of("ok"), SECRET_SOURCE);

        String md = PluginIssueReporter.render(input, false, HOME);

        assertFalse(md.contains("GEHEIMER_QUELLTEXT"), md);
        assertTrue(md.contains("Nicht beigefügt"), md);
    }

    @Test
    void reportContainsSourceOnlyWithExplicitConsent() {
        PluginIssueReporter.Input input = input(List.of("ok"), SECRET_SOURCE);

        String md = PluginIssueReporter.render(input, true, HOME);

        assertTrue(md.contains("GEHEIMER_QUELLTEXT"), md);
    }

    @Test
    void reportContainsVersionsServerStatusAndRedactedLog() {
        PluginIssueReporter.Input input = input(List.of("Laden von /Users/tester/proj/main.vjava"), "");

        String md = PluginIssueReporter.render(input, false, HOME);

        assertTrue(md.contains("- Plugin: 1.2.3"), md);
        assertTrue(md.contains("- Java: 21"), md);
        assertTrue(md.contains("LSP läuft"), md);
        assertTrue(md.contains("Laden von ~/proj/main.vjava"), md);
        assertFalse(md.contains(HOME), md);
    }

    @Test
    void logIsLimitedToLastLines() {
        List<String> logs = new ArrayList<>();
        for (int i = 0; i < PluginIssueReporter.MAX_LOG_LINES + 5; i++) {
            logs.add("zeile " + i);
        }

        String md = PluginIssueReporter.render(input(logs, ""), false, HOME);

        assertFalse(md.contains("zeile 4\n"), md);
        assertTrue(md.contains("zeile 5\n"), md);
        assertEquals(1, md.split("zeile 204\n", -1).length - 1);
    }

    private static PluginIssueReporter.Input input(List<String> logs, String excerpt) {
        return new PluginIssueReporter.Input("1.2.3", "IDE 2026.1", "21", "LSP läuft", logs, excerpt);
    }
}
