package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link LanguageChangelog} ({@code #5396}): Ein hinzugefügtes Schlüsselwort erscheint automatisch
 * im Changelog.
 */
class LanguageChangelogTest {

    @Test
    void addedKeywordAppearsInChangelog() {
        LanguageChangelog.Snapshot v1 = new LanguageChangelog.Snapshot(
                "1.0.0", Set.of("say", "label"), Set.of("de.swfdtf.parser.Lexer"));
        LanguageChangelog.Snapshot v2 = new LanguageChangelog.Snapshot(
                "1.1.0", Set.of("say", "label", "ereignis"), Set.of("de.swfdtf.parser.Lexer"));

        String md = LanguageChangelog.markdown(v1, v2);

        assertTrue(md.contains("# Sprachänderungen 1.0.0 → 1.1.0"), md);
        assertTrue(md.contains("### Hinzugefügt\n- `ereignis`\n"), md);
        assertTrue(!md.contains("`say`"), "Unveränderte Schlüsselwörter gehören nicht in den Bericht");
    }

    @Test
    void removedApiSymbolIsListed() {
        LanguageChangelog.Snapshot v1 = new LanguageChangelog.Snapshot(
                "1.0.0", Set.of(), Set.of("a.Old", "a.Kept"));
        LanguageChangelog.Snapshot v2 = new LanguageChangelog.Snapshot(
                "1.1.0", Set.of(), Set.of("a.Kept"));

        String md = LanguageChangelog.markdown(v1, v2);

        assertTrue(md.contains("### Entfernt\n- `a.Old`\n"), md);
    }

    @Test
    void identicalVersionsReportNoChanges() {
        LanguageChangelog.Snapshot v = new LanguageChangelog.Snapshot("1.0.0", Set.of("say"), Set.of());

        assertTrue(LanguageChangelog.markdown(v, v).contains("Keine Änderungen."));
    }
}
