package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fehlerbericht-Assistent für das Plugin ({@code #5397}): stellt aus Versionen, Server-Status und Logs eine
 * vorbefüllte Issue-Vorlage als Markdown zusammen.
 *
 * <p>Quelltexte werden nur aufgenommen, wenn der Nutzer ausdrücklich zustimmt ({@code sourceConsent}). Im Log wird
 * das Benutzerverzeichnis durch {@code ~} ersetzt. Der Bericht öffnet nicht selbst einen Browser; das Öffnen der
 * Vorlage bleibt Aufgabe der aufrufenden Oberfläche.</p>
 */
public final class PluginIssueReporter {

    /** Maximale Anzahl übernommener Logzeilen (die letzten). */
    public static final int MAX_LOG_LINES = 200;

    private PluginIssueReporter() {
    }

    /**
     * Eingabedaten des Berichts.
     *
     * @param pluginVersion Version des Plugins
     * @param ideVersion    Version der IDE bzw. des Editors
     * @param javaVersion   Laufzeitversion der Java-Umgebung
     * @param serverStatus  Kurzbeschreibung des Language-Servers
     * @param logLines      Logzeilen in Reihenfolge
     * @param sourceExcerpt Quelltextausschnitt, nur bei Zustimmung verwendet
     */
    public record Input(
            String pluginVersion,
            String ideVersion,
            String javaVersion,
            String serverStatus,
            List<String> logLines,
            String sourceExcerpt) {

        /**
         * Validiert die Eingaben und kopiert die Logzeilen.
         *
         * @param pluginVersion Plugin-Version
         * @param ideVersion    IDE-Version
         * @param javaVersion   Java-Version
         * @param serverStatus  Server-Status
         * @param logLines      Logzeilen
         * @param sourceExcerpt Quelltextausschnitt
         * @throws NullPointerException bei {@code null}-Pflichtfeldern
         */
        public Input {
            Objects.requireNonNull(pluginVersion, "pluginVersion");
            Objects.requireNonNull(ideVersion, "ideVersion");
            Objects.requireNonNull(javaVersion, "javaVersion");
            Objects.requireNonNull(serverStatus, "serverStatus");
            logLines = List.copyOf(Objects.requireNonNull(logLines, "logLines"));
            Objects.requireNonNull(sourceExcerpt, "sourceExcerpt");
        }
    }

    /**
     * Erzeugt die Issue-Vorlage.
     *
     * @param input         Eingabedaten
     * @param sourceConsent {@code true}, wenn der Nutzer den Quelltext ausdrücklich freigegeben hat
     * @param homeDir       Benutzerverzeichnis, das im Log durch {@code ~} ersetzt wird
     * @return Markdown-Text der Vorlage
     */
    public static String render(Input input, boolean sourceConsent, String homeDir) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(homeDir, "homeDir");
        List<String> lines = new ArrayList<>();
        lines.add("## Beschreibung");
        lines.add("");
        lines.add("<!-- Bitte beschreiben Sie, was passiert ist und was Sie erwartet haben. -->");
        lines.add("");
        lines.add("## Umgebung");
        lines.add("");
        lines.add("- Plugin: " + input.pluginVersion());
        lines.add("- IDE: " + input.ideVersion());
        lines.add("- Java: " + input.javaVersion());
        lines.add("");
        lines.add("## Server-Status");
        lines.add("");
        lines.add(input.serverStatus());
        lines.add("");
        appendLog(lines, input.logLines(), homeDir);
        appendSource(lines, input.sourceExcerpt(), sourceConsent);
        return String.join("\n", lines) + "\n";
    }

    private static void appendLog(List<String> lines, List<String> logLines, String homeDir) {
        int from = Math.max(0, logLines.size() - MAX_LOG_LINES);
        lines.add("## Log (letzte " + (logLines.size() - from) + " Zeilen)");
        lines.add("");
        lines.add("```");
        for (int i = from; i < logLines.size(); i++) {
            lines.add(redact(logLines.get(i), homeDir));
        }
        lines.add("```");
        lines.add("");
    }

    private static void appendSource(List<String> lines, String excerpt, boolean consent) {
        lines.add("## Quelltext");
        lines.add("");
        if (!consent) {
            lines.add("Nicht beigefügt: keine ausdrückliche Zustimmung.");
            lines.add("");
            return;
        }
        lines.add("```");
        lines.add(excerpt);
        lines.add("```");
        lines.add("");
    }

    private static String redact(String line, String homeDir) {
        if (homeDir.isEmpty()) {
            return line;
        }
        return line.replace(homeDir, "~");
    }
}
