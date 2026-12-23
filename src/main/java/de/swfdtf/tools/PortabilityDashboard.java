package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Datenmodell des Portabilitäts-Dashboards ({@code #5545}). Je Zielplattform hält es den Status des letzten Builds,
 * die Testergebnisse und die offenen Befunde des {@link PortabilityLinter}. Jeder Build scannt den Quellbaum neu, so
 * dass die Befunde dem aktuellen Stand entsprechen. Jeder Befund verweist über eine {@link SourceLink} auf seine
 * Quellzeile.
 *
 * <p>Die Anzeige im Studio ist nicht Teil dieser Klasse; {@link #render(Snapshot)} liefert die Textdarstellung.</p>
 */
public final class PortabilityDashboard {

    /** Ergebnis des letzten Builds einer Zielplattform. */
    public enum BuildStatus {
        /** Noch kein Build für dieses Ziel. */
        NOT_BUILT,
        /** Build erfolgreich. */
        PASSED,
        /** Build fehlgeschlagen. */
        FAILED
    }

    /**
     * Verweis auf eine Quellzeile.
     *
     * @param file absoluter Pfad der Datei
     * @param line Zeile, 1-basiert
     */
    public record SourceLink(String file, int line) {

        /**
         * Darstellung im Format {@code datei:zeile}.
         *
         * @return Verweis als Text
         */
        @Override
        public String toString() {
            return file + ":" + line;
        }
    }

    /**
     * Befund eines Ziels.
     *
     * @param source Verweis auf die Quellzeile
     * @param api    verbotene oder nicht portable API
     * @param reason Begründung
     */
    public record Issue(SourceLink source, String api, String reason) {
    }

    /**
     * Zustand einer Zielplattform.
     *
     * @param target      Zielplattform
     * @param build       Status des letzten Builds
     * @param testsPassed bestandene Tests des letzten Laufs
     * @param testsFailed fehlgeschlagene Tests des letzten Laufs
     * @param issues      offene Kompatibilitätsbefunde, nach Datei und Zeile sortiert
     */
    public record Row(PortabilityLinter.Target target, BuildStatus build, int testsPassed, int testsFailed,
                      List<Issue> issues) {

        /**
         * Erzeugt die Zeile und kopiert die Befundliste.
         *
         * @param target      Zielplattform
         * @param build       Status des letzten Builds
         * @param testsPassed bestandene Tests
         * @param testsFailed fehlgeschlagene Tests
         * @param issues      Befunde
         */
        public Row {
            issues = List.copyOf(issues);
        }
    }

    /**
     * Gesamtzustand nach einem Build.
     *
     * @param buildCount Anzahl der verarbeiteten Builds
     * @param rows       eine Zeile je Zielplattform in Aufzählungsreihenfolge
     */
    public record Snapshot(long buildCount, List<Row> rows) {

        /**
         * Erzeugt den Zustand und kopiert die Zeilen.
         *
         * @param buildCount Anzahl der verarbeiteten Builds
         * @param rows       Zeilen je Zielplattform
         */
        public Snapshot {
            rows = List.copyOf(rows);
        }
    }

    private final Map<PortabilityLinter.Target, Row> rows = new EnumMap<>(PortabilityLinter.Target.class);
    private long buildCount;

    /** Erzeugt ein leeres Dashboard ohne Builds. */
    public PortabilityDashboard() {
        // Zustand startet leer; Zeilen entstehen mit dem ersten Build je Ziel.
    }

    /**
     * Verarbeitet einen Build: scannt den Quellbaum für das Ziel neu und ersetzt die Zeile dieses Ziels.
     *
     * @param sourceRoot  Projekt- oder Plugin-Wurzel
     * @param target      Zielplattform
     * @param build       Status des Builds
     * @param testsPassed bestandene Tests
     * @param testsFailed fehlgeschlagene Tests
     * @return Zustand nach dem Build
     * @throws IOException wenn der Quellbaum nicht gelesen werden kann
     */
    public synchronized Snapshot onBuild(Path sourceRoot, PortabilityLinter.Target target, BuildStatus build,
                                         int testsPassed, int testsFailed) throws IOException {
        Path base = sourceRoot.toAbsolutePath().normalize();
        List<Issue> issues = new ArrayList<>();
        for (PortabilityLinter.Finding f : PortabilityLinter.scanTree(base, target)) {
            String absolute = base.resolve(f.file()).toString();
            issues.add(new Issue(new SourceLink(absolute, f.line()), f.api(), f.reason()));
        }
        rows.put(target, new Row(target, build, testsPassed, testsFailed, issues));
        buildCount++;
        return snapshot();
    }

    /**
     * Liefert den aktuellen Zustand; Ziele ohne Build erscheinen mit Status {@link BuildStatus#NOT_BUILT}.
     *
     * @return Zustand
     */
    public synchronized Snapshot snapshot() {
        List<Row> out = new ArrayList<>();
        for (PortabilityLinter.Target t : PortabilityLinter.Target.values()) {
            out.add(rows.getOrDefault(t, new Row(t, BuildStatus.NOT_BUILT, 0, 0, List.of())));
        }
        return new Snapshot(buildCount, out);
    }

    /**
     * Textdarstellung: je Ziel eine Kopfzeile, darunter je Befund eine Zeile mit {@code datei:zeile}.
     *
     * @param snapshot Zustand
     * @return Zeilen des Berichts
     */
    public static List<String> render(Snapshot snapshot) {
        List<String> lines = new ArrayList<>();
        for (Row row : snapshot.rows()) {
            lines.add(row.target().name() + ": Build " + row.build().name() + ", Tests "
                    + row.testsPassed() + " bestanden / " + row.testsFailed() + " fehlgeschlagen, "
                    + row.issues().size() + " Befunde");
            for (Issue issue : row.issues()) {
                lines.add("  " + issue.source() + " " + issue.api() + " — " + issue.reason());
            }
        }
        return lines;
    }
}
