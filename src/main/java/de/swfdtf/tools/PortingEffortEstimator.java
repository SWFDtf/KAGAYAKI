package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Portierungsaufwand-Schätzer ({@code #5599}). Prüft ein Projekt auf Java-APIs und Binärdateien, die auf einer
 * Zielplattform nicht verfügbar sind, und zählt die blockierenden Befunde je Plattform. Der Aufwand ist eine
 * Heuristik ({@link #HOURS_PER_BLOCKER} je Befund), keine Messung.
 *
 * <p>Java-Quelltext wird über {@link PortabilityLinter#scanTree} geprüft. Binärdateien im Projekt werden
 * nach Dateiendung bewertet: native Bibliotheken ({@code .dll}, {@code .dylib}, {@code .exe}) blockieren alle
 * Ziele, {@code .so} sowie Plugin-JARs ({@code .jar}) Web und iOS, weil dort kein dynamisches Laden möglich ist.</p>
 */
public final class PortingEffortEstimator {

    /** Aufwand in Stunden je blockierendem Befund (Heuristik). */
    public static final double HOURS_PER_BLOCKER = 2.0;

    private static final Set<PortabilityLinter.Target> ALL_TARGETS = Set.of(PortabilityLinter.Target.values());
    private static final Set<PortabilityLinter.Target> WEB_AND_IOS =
            Set.of(PortabilityLinter.Target.WEB, PortabilityLinter.Target.IOS);
    private static final Set<String> SKIPPED_DIRECTORIES = Set.of("build", "run", "dist", ".git", ".gradle");

    private PortingEffortEstimator() {
    }

    /**
     * Blockierender Befund einer Zielplattform.
     *
     * @param location Fundstelle relativ zur Projektwurzel, mit {@code /} als Trenner; bei Java mit Zeilennummer
     * @param api      verbotene API oder Art der Binärdatei
     * @param reason   Begründung
     */
    public record Blocker(String location, String api, String reason) {
    }

    /**
     * Ergebnis für eine Zielplattform.
     *
     * @param target   Zielplattform
     * @param blockers blockierende Befunde in stabiler Reihenfolge
     */
    public record PlatformEstimate(PortabilityLinter.Target target, List<Blocker> blockers) {

        /**
         * Kompakter Konstruktor: kopiert die Befundliste unveränderlich.
         */
        public PlatformEstimate {
            blockers = List.copyOf(blockers);
        }

        /**
         * Ob mindestens ein Befund das Ziel blockiert.
         *
         * @return {@code true}, wenn blockierende Befunde vorliegen
         */
        public boolean blocked() {
            return !blockers.isEmpty();
        }

        /**
         * Geschätzter Aufwand in Stunden.
         *
         * @return Befundanzahl mal {@link PortingEffortEstimator#HOURS_PER_BLOCKER}
         */
        public double effortHours() {
            return blockers.size() * HOURS_PER_BLOCKER;
        }
    }

    /**
     * Gesamtbericht über alle Zielplattformen.
     *
     * @param platforms je Zielplattform ein Ergebnis
     */
    public record Report(List<PlatformEstimate> platforms) {

        /**
         * Kompakter Konstruktor: kopiert die Plattformliste unveränderlich.
         */
        public Report {
            platforms = List.copyOf(platforms);
        }
    }

    private record AssetRule(String api, String reason, Set<PortabilityLinter.Target> targets) {
    }

    /**
     * Schätzt den Portierungsaufwand eines Projektverzeichnisses.
     *
     * @param root Projektwurzel
     * @return Bericht mit einem Ergebnis je {@link PortabilityLinter.Target}
     * @throws IOException wenn das Projekt nicht gelesen werden kann
     */
    public static Report estimate(Path root) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Map<PortabilityLinter.Target, List<Blocker>> byTarget = new EnumMap<>(PortabilityLinter.Target.class);
        for (PortabilityLinter.Target target : PortabilityLinter.Target.values()) {
            List<Blocker> blockers = new ArrayList<>();
            for (PortabilityLinter.Finding finding : PortabilityLinter.scanTree(base, target)) {
                blockers.add(new Blocker(finding.file() + ":" + finding.line(), finding.api(), finding.reason()));
            }
            byTarget.put(target, blockers);
        }
        for (Path file : projectFiles(base)) {
            AssetRule rule = assetRule(file.getFileName().toString());
            if (rule == null) {
                continue;
            }
            String location = base.relativize(file).toString().replace('\\', '/');
            for (PortabilityLinter.Target target : rule.targets()) {
                byTarget.get(target).add(new Blocker(location, rule.api(), rule.reason()));
            }
        }
        List<PlatformEstimate> platforms = new ArrayList<>();
        for (PortabilityLinter.Target target : PortabilityLinter.Target.values()) {
            List<Blocker> blockers = new ArrayList<>(byTarget.get(target));
            blockers.sort(Comparator.comparing(Blocker::location).thenComparing(Blocker::api));
            platforms.add(new PlatformEstimate(target, blockers));
        }
        return new Report(platforms);
    }

    /**
     * Textdarstellung des Berichts: je Plattform Status, Aufwand und die blockierenden Befunde.
     *
     * @param report Bericht aus {@link #estimate(Path)}
     * @return mehrzeiliger Text
     */
    public static String render(Report report) {
        StringBuilder text = new StringBuilder();
        for (PlatformEstimate platform : report.platforms()) {
            text.append(platform.target()).append(": ").append(platform.blocked() ? "BLOCKIERT" : "portabel")
                    .append(", Aufwand ").append(String.format(Locale.ROOT, "%.1f", platform.effortHours()))
                    .append(" h\n");
            for (Blocker blocker : platform.blockers()) {
                text.append("  - ").append(blocker.location()).append(" [").append(blocker.api()).append("] ")
                        .append(blocker.reason()).append('\n');
            }
        }
        return text.toString();
    }

    private static AssetRule assetRule(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".dll") || lower.endsWith(".dylib") || lower.endsWith(".exe")) {
            return new AssetRule("native-binary", "Native Bibliothek oder Programm ist auf diesem Ziel nicht ladbar",
                    ALL_TARGETS);
        }
        if (lower.endsWith(".so")) {
            return new AssetRule("native-binary", "Native Bibliothek ist auf diesem Ziel nicht ladbar", WEB_AND_IOS);
        }
        if (lower.endsWith(".jar")) {
            return new AssetRule("plugin-jar", "Plugin-JAR wird dynamisch geladen; auf diesem Ziel nicht verfügbar",
                    WEB_AND_IOS);
        }
        return null;
    }

    private static List<Path> projectFiles(Path base) throws IOException {
        try (Stream<Path> walk = Files.walk(base)) {
            return walk.filter(Files::isRegularFile)
                    .filter(file -> !SKIPPED_DIRECTORIES.contains(base.relativize(file).getName(0).toString()))
                    .sorted()
                    .toList();
        }
    }
}
