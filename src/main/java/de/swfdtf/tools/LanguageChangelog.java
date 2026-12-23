package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Erzeugt einen Änderungsbericht zwischen zwei Sprachversionen aus Grammatik- und API-Diffs ({@code #5396}).
 *
 * <p>Ein {@link Snapshot} hält je Sprachversion die Schlüsselwörter der Grammatik und die API-Symbole. Der Bericht
 * vergleicht beide Mengen und listet Hinzugefügtes und Entferntes sortiert als Markdown. Jedes neue Schlüsselwort
 * oder Symbol im neuen Snapshot erscheint damit automatisch im Changelog.</p>
 */
public final class LanguageChangelog {

    private LanguageChangelog() {
    }

    /**
     * Stand einer Sprachversion.
     *
     * @param version     Versionsbezeichnung, z. B. {@code 1.1.0}
     * @param keywords    Schlüsselwörter der Grammatik
     * @param apiSymbols  API-Symbole (z. B. vollqualifizierte Namen)
     */
    public record Snapshot(String version, Set<String> keywords, Set<String> apiSymbols) {

        /**
         * Validiert und kopiert die Mengen unveränderlich.
         *
         * @param version    Versionsbezeichnung
         * @param keywords   Schlüsselwörter
         * @param apiSymbols API-Symbole
         * @throws NullPointerException bei {@code null}-Werten
         */
        public Snapshot {
            Objects.requireNonNull(version, "version");
            keywords = Set.copyOf(Objects.requireNonNull(keywords, "keywords"));
            apiSymbols = Set.copyOf(Objects.requireNonNull(apiSymbols, "apiSymbols"));
        }
    }

    /**
     * Erzeugt den Änderungsbericht von {@code from} nach {@code to}.
     *
     * @param from Ausgangsversion
     * @param to   Zielversion
     * @return Markdown-Bericht; ohne Unterschiede ein Hinweis darauf
     */
    public static String markdown(Snapshot from, Snapshot to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        List<String> lines = new ArrayList<>();
        lines.add("# Sprachänderungen " + from.version() + " → " + to.version());
        lines.add("");
        boolean any = appendSection(lines, "Schlüsselwörter", from.keywords(), to.keywords());
        any |= appendSection(lines, "API", from.apiSymbols(), to.apiSymbols());
        if (!any) {
            lines.add("Keine Änderungen.");
        }
        return String.join("\n", lines) + "\n";
    }

    private static boolean appendSection(List<String> lines, String title, Set<String> before, Set<String> after) {
        Set<String> added = new TreeSet<>(after);
        added.removeAll(before);
        Set<String> removed = new TreeSet<>(before);
        removed.removeAll(after);
        if (added.isEmpty() && removed.isEmpty()) {
            return false;
        }
        lines.add("## " + title);
        lines.add("");
        appendBullets(lines, "Hinzugefügt", added);
        appendBullets(lines, "Entfernt", removed);
        return true;
    }

    private static void appendBullets(List<String> lines, String heading, Set<String> items) {
        if (items.isEmpty()) {
            return;
        }
        lines.add("### " + heading);
        for (String item : items) {
            lines.add("- `" + item + "`");
        }
        lines.add("");
    }
}
