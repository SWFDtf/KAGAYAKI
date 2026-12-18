package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * CI-Performance-Budget-Gate ({@code #3232}, Messbasis {@code #3231}): liest das JMH-JSON-Profil
 * ({@code ./gradlew jmh}), vergleicht jede Messung mit einer gespeicherten Baseline und markiert Einbrüche über
 * {@link #DEFAULT_THRESHOLD_PERCENT} Prozent als Fehler (Exit-Code {@link #EXIT_REGRESSION}).
 *
 * <p>Verglichen werden die Primärmetrik (Zeit je Operation bzw. Durchsatz, Richtung je nach JMH-Modus) und, falls in
 * der Baseline vorhanden, die Allokationsrate {@code gc.alloc.rate.norm} (Bytes je Operation; Wachstum um mehr als die
 * Schwelle <em>und</em> mehr als {@link #ALLOCATION_NOISE_FLOOR_BYTES}). Fehlt eine
 * Baseline-Messung im aktuellen Profil, schlägt das Gate ebenfalls fehl. Eine Baseline gilt nur für die Umgebung, auf
 * der sie aufgenommen wurde ({@link #environment()}); bei abweichender Umgebung wird der Vergleich ohne Fehler
 * übersprungen, außer {@code strict} ist gesetzt.</p>
 *
 * <p>Die „Varianz“ eines Profils ist die relative Standardabweichung (Variationskoeffizient in Prozent) der
 * Iterationsmesswerte über alle Forks; {@link #varianceViolations(List, double)} prüft sie gegen
 * {@link #MAX_VARIANCE_PERCENT}.</p>
 */
public final class PerformanceBudgetGate {

    /** Kennung des Baseline-Formats. */
    public static final String BASELINE_SCHEMA = "kagayaki.perf-baseline/v1";
    /** Standard-Schwelle für Regressionen in Prozent. */
    public static final double DEFAULT_THRESHOLD_PERCENT = 5.0;
    /** Höchste zulässige relative Standardabweichung eines Profils in Prozent. */
    public static final double MAX_VARIANCE_PERCENT = 3.0;
    /**
     * Absoluter Mindestzuwachs in Bytes je Operation, ab dem eine Allokationsregression zählt (die gemessene Rate
     * schwankt bei kleinen Allokationen um mehrere hundert Bytes, ohne dass sich der Code geändert hat).
     */
    public static final double ALLOCATION_NOISE_FLOOR_BYTES = 1024.0;
    /** Exit-Code: Regression oder Varianzverletzung. */
    public static final int EXIT_REGRESSION = 2;
    /** Exit-Code: falsche Aufrufargumente oder unlesbare Dateien. */
    public static final int EXIT_USAGE = 1;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Eine Messung aus dem JMH-Profil.
     *
     * @param benchmark         vollqualifizierter Benchmark-Name
     * @param mode              JMH-Modus ({@code avgt}, {@code thrpt}, {@code sample}, {@code ss})
     * @param unit              Einheit der Primärmetrik
     * @param score             Mittelwert der Primärmetrik
     * @param relativeStdDevPercent relative Standardabweichung der Iterationswerte in Prozent
     * @param allocBytesPerOp   Allokation in Bytes je Operation oder {@link Double#NaN}
     */
    public record Measurement(String benchmark, String mode, String unit, double score,
                              double relativeStdDevPercent, double allocBytesPerOp) {

        /** Prüft Pflichtfelder. */
        public Measurement {
            Objects.requireNonNull(benchmark, "benchmark");
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(unit, "unit");
        }

        /**
         * Gibt an, ob ein höherer Wert besser ist.
         *
         * @return {@code true} bei Durchsatz-Modi
         */
        public boolean higherIsBetter() {
            return "thrpt".equals(mode);
        }
    }

    /**
     * Gespeicherte Baseline.
     *
     * @param environment      Aufnahmeumgebung
     * @param thresholdPercent Regressionsschwelle in Prozent
     * @param entries          Messwerte je Benchmark-Name
     */
    public record Baseline(String environment, double thresholdPercent, SortedMap<String, Measurement> entries) {

        /** Kopiert die Einträge unveränderlich. */
        public Baseline {
            Objects.requireNonNull(environment, "environment");
            entries = java.util.Collections.unmodifiableSortedMap(new TreeMap<>(entries));
        }
    }

    /** Ergebnis eines Einzelvergleichs. */
    public enum Status {
        /** Innerhalb des Budgets. */
        OK,
        /** Schneller als die Baseline (informativ). */
        IMPROVED,
        /** Zeit/Durchsatz verschlechtert sich um mehr als die Schwelle. */
        REGRESSION,
        /** Allokationsrate wächst um mehr als die Schwelle. */
        ALLOCATION_REGRESSION,
        /** Benchmark der Baseline fehlt im Profil. */
        MISSING
    }

    /**
     * Befund zu einer Messung.
     *
     * @param benchmark         Benchmark-Name
     * @param status            Ergebnis
     * @param baselineScore     Baseline-Wert
     * @param currentScore      aktueller Wert ({@link Double#NaN} bei {@link Status#MISSING})
     * @param regressionPercent Verschlechterung in Prozent (negativ = besser)
     */
    public record Finding(String benchmark, Status status, double baselineScore, double currentScore,
                          double regressionPercent) {

        /**
         * Gibt an, ob der Befund das Gate fehlschlagen lässt.
         *
         * @return {@code true} bei Regression, Allokationsregression oder fehlender Messung
         */
        public boolean failing() {
            return status == Status.REGRESSION || status == Status.ALLOCATION_REGRESSION
                    || status == Status.MISSING;
        }
    }

    /**
     * Gesamturteil.
     *
     * @param findings Befunde je Baseline-Eintrag
     * @param skipped  {@code true}, wenn der Vergleich wegen fremder Umgebung übersprungen wurde
     * @param note     Hinweistext bei {@code skipped}, sonst leer
     */
    public record Verdict(List<Finding> findings, boolean skipped, String note) {

        /** Kopiert die Befunde unveränderlich. */
        public Verdict {
            findings = List.copyOf(findings);
        }

        /**
         * Gibt an, ob das Gate besteht.
         *
         * @return {@code true}, wenn übersprungen oder kein Befund fehlschlägt
         */
        public boolean passed() {
            return skipped || findings.stream().noneMatch(Finding::failing);
        }
    }

    private PerformanceBudgetGate() {
    }

    /**
     * Beschreibt die laufende Umgebung für Baselines.
     *
     * @return {@code os.name/os.arch/<Kerne> cores/java <Feature-Version>}
     */
    public static String environment() {
        return System.getProperty("os.name") + "/" + System.getProperty("os.arch") + "/"
                + Runtime.getRuntime().availableProcessors() + " cores/java " + Runtime.version().feature();
    }

    /**
     * Liest ein JMH-JSON-Profil.
     *
     * @param json Inhalt von {@code -rf json}
     * @return Messungen in Dateireihenfolge
     * @throws IllegalArgumentException wenn das JSON kein JMH-Profil ist
     */
    public static List<Measurement> parseJmh(String json) {
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonArray()) {
            throw new IllegalArgumentException("JMH-Profil muss ein JSON-Array sein");
        }
        List<Measurement> result = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray()) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject primary = entry.getAsJsonObject("primaryMetric");
            if (primary == null || !entry.has("benchmark")) {
                throw new IllegalArgumentException("Eintrag ohne benchmark/primaryMetric");
            }
            double alloc = Double.NaN;
            JsonObject secondary = entry.has("secondaryMetrics") ? entry.getAsJsonObject("secondaryMetrics") : null;
            if (secondary != null) {
                for (Map.Entry<String, JsonElement> m : secondary.entrySet()) {
                    if (m.getKey().endsWith("gc.alloc.rate.norm")) {
                        alloc = m.getValue().getAsJsonObject().get("score").getAsDouble();
                    }
                }
            }
            result.add(new Measurement(entry.get("benchmark").getAsString(), entry.get("mode").getAsString(),
                    primary.get("scoreUnit").getAsString(), primary.get("score").getAsDouble(),
                    relativeStdDevPercent(primary), alloc));
        }
        return List.copyOf(result);
    }

    /**
     * Liest ein JMH-JSON-Profil aus einer Datei.
     *
     * @param file Profildatei
     * @return Messungen
     * @throws IOException bei Lesefehlern
     */
    public static List<Measurement> parseJmh(Path file) throws IOException {
        return parseJmh(Files.readString(file, StandardCharsets.UTF_8));
    }

    private static double relativeStdDevPercent(JsonObject primary) {
        List<Double> values = new ArrayList<>();
        JsonElement raw = primary.get("rawData");
        if (raw != null && raw.isJsonArray()) {
            for (JsonElement fork : raw.getAsJsonArray()) {
                if (fork.isJsonArray()) {
                    for (JsonElement v : fork.getAsJsonArray()) {
                        values.add(v.getAsDouble());
                    }
                }
            }
        }
        if (values.size() < 2) {
            return 0.0;
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        if (mean == 0.0) {
            return 0.0;
        }
        double sumSq = 0.0;
        for (double v : values) {
            sumSq += (v - mean) * (v - mean);
        }
        return Math.sqrt(sumSq / (values.size() - 1)) / Math.abs(mean) * 100.0;
    }

    /**
     * Liefert alle Messungen, deren relative Standardabweichung die Grenze erreicht oder überschreitet.
     *
     * @param measurements Messungen
     * @param maxPercent   Grenze in Prozent
     * @return lesbare Meldungen (leer = alle unter der Grenze)
     */
    public static List<String> varianceViolations(List<Measurement> measurements, double maxPercent) {
        List<String> violations = new ArrayList<>();
        for (Measurement m : measurements) {
            if (!(m.relativeStdDevPercent() < maxPercent)) {
                violations.add(String.format(Locale.ROOT, "%s: Varianz %.2f %% >= %.2f %%", m.benchmark(),
                        m.relativeStdDevPercent(), maxPercent));
            }
        }
        return violations;
    }

    /**
     * Erzeugt das JSON einer Baseline aus einem Profil.
     *
     * @param measurements     Messungen
     * @param environment      Aufnahmeumgebung
     * @param thresholdPercent Schwelle in Prozent
     * @return JSON-Text
     */
    public static String baselineJson(List<Measurement> measurements, String environment, double thresholdPercent) {
        JsonObject root = new JsonObject();
        root.addProperty("schema", BASELINE_SCHEMA);
        root.addProperty("environment", environment);
        root.addProperty("thresholdPercent", thresholdPercent);
        JsonObject benchmarks = new JsonObject();
        SortedMap<String, Measurement> sorted = new TreeMap<>();
        measurements.forEach(m -> sorted.put(m.benchmark(), m));
        for (Measurement m : sorted.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("mode", m.mode());
            o.addProperty("unit", m.unit());
            o.addProperty("score", m.score());
            if (!Double.isNaN(m.allocBytesPerOp())) {
                o.addProperty("allocBytesPerOp", m.allocBytesPerOp());
            }
            benchmarks.add(m.benchmark(), o);
        }
        root.add("benchmarks", benchmarks);
        return GSON.toJson(root) + "\n";
    }

    /**
     * Liest eine Baseline.
     *
     * @param json Baseline-JSON
     * @return Baseline
     * @throws IllegalArgumentException bei falschem Schema
     */
    public static Baseline parseBaseline(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("schema") || !BASELINE_SCHEMA.equals(root.get("schema").getAsString())) {
            throw new IllegalArgumentException("Unbekanntes Baseline-Schema");
        }
        SortedMap<String, Measurement> entries = new TreeMap<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("benchmarks").entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            double alloc = o.has("allocBytesPerOp") ? o.get("allocBytesPerOp").getAsDouble() : Double.NaN;
            entries.put(e.getKey(), new Measurement(e.getKey(), o.get("mode").getAsString(),
                    o.get("unit").getAsString(), o.get("score").getAsDouble(), 0.0, alloc));
        }
        return new Baseline(root.get("environment").getAsString(), root.get("thresholdPercent").getAsDouble(),
                entries);
    }

    /**
     * Vergleicht ein Profil mit der Baseline.
     *
     * @param current     aktuelle Messungen
     * @param baseline    Baseline
     * @param environment aktuelle Umgebung (siehe {@link #environment()})
     * @param strict      {@code true}: auch bei fremder Umgebung vergleichen
     * @return Urteil
     */
    public static Verdict compare(List<Measurement> current, Baseline baseline, String environment, boolean strict) {
        if (!strict && !baseline.environment().equals(environment)) {
            return new Verdict(List.of(), true, "Baseline stammt aus '" + baseline.environment()
                    + "', aktuell '" + environment + "': Vergleich übersprungen (--strict erzwingt ihn)");
        }
        Map<String, Measurement> byName = new TreeMap<>();
        current.forEach(m -> byName.put(m.benchmark(), m));
        List<Finding> findings = new ArrayList<>();
        for (Measurement base : baseline.entries().values()) {
            Measurement now = byName.get(base.benchmark());
            if (now == null) {
                findings.add(new Finding(base.benchmark(), Status.MISSING, base.score(), Double.NaN, Double.NaN));
                continue;
            }
            double regression = base.higherIsBetter()
                    ? (base.score() - now.score()) / base.score() * 100.0
                    : (now.score() - base.score()) / base.score() * 100.0;
            Status status = Status.OK;
            if (regression > baseline.thresholdPercent()) {
                status = Status.REGRESSION;
            } else if (regression < -baseline.thresholdPercent()) {
                status = Status.IMPROVED;
            }
            if (status != Status.REGRESSION && !Double.isNaN(base.allocBytesPerOp())
                    && !Double.isNaN(now.allocBytesPerOp())
                    && now.allocBytesPerOp() > Math.max(
                            base.allocBytesPerOp() * (1.0 + baseline.thresholdPercent() / 100.0),
                            base.allocBytesPerOp() + ALLOCATION_NOISE_FLOOR_BYTES)) {
                status = Status.ALLOCATION_REGRESSION;
                regression = (now.allocBytesPerOp() - base.allocBytesPerOp())
                        / Math.max(1.0, base.allocBytesPerOp()) * 100.0;
            }
            findings.add(new Finding(base.benchmark(), status, base.score(), now.score(), regression));
        }
        return new Verdict(findings, false, "");
    }

    /**
     * Formatiert ein Urteil für die Konsole.
     *
     * @param verdict Urteil
     * @return mehrzeiliger Bericht
     */
    public static String describe(Verdict verdict) {
        StringBuilder sb = new StringBuilder();
        if (verdict.skipped()) {
            return "PERF-GATE übersprungen: " + verdict.note() + "\n";
        }
        for (Finding f : verdict.findings()) {
            sb.append(String.format(Locale.ROOT, "%-14s %s (Baseline %.4f, aktuell %.4f, %+.2f %%)%n", f.status(),
                    f.benchmark(), f.baselineScore(), f.currentScore(), f.regressionPercent()));
        }
        sb.append(verdict.passed() ? "PERF-GATE bestanden\n" : "PERF-GATE FEHLGESCHLAGEN\n");
        return sb.toString();
    }

    /**
     * Kommandozeile: {@code compare <profil.json> <baseline.json> [--strict]},
     * {@code update <profil.json> <baseline.json>} oder {@code variance <profil.json>}.
     *
     * @param args Argumente
     * @param out  Ausgabe
     * @return Exit-Code ({@code 0}, {@link #EXIT_USAGE} oder {@link #EXIT_REGRESSION})
     */
    public static int runCli(String[] args, PrintStream out) {
        try {
            if (args.length >= 3 && "compare".equals(args[0])) {
                Verdict verdict = compare(parseJmh(Path.of(args[1])),
                        parseBaseline(Files.readString(Path.of(args[2]), StandardCharsets.UTF_8)), environment(),
                        args.length > 3 && "--strict".equals(args[3]));
                out.print(describe(verdict));
                return verdict.passed() ? 0 : EXIT_REGRESSION;
            }
            if (args.length == 3 && "update".equals(args[0])) {
                Path target = Path.of(args[2]);
                if (target.getParent() != null) {
                    Files.createDirectories(target.getParent());
                }
                Files.writeString(target, baselineJson(parseJmh(Path.of(args[1])), environment(),
                        DEFAULT_THRESHOLD_PERCENT), StandardCharsets.UTF_8);
                out.println("Baseline geschrieben: " + target);
                return 0;
            }
            if (args.length == 2 && "variance".equals(args[0])) {
                List<String> violations = varianceViolations(parseJmh(Path.of(args[1])), MAX_VARIANCE_PERCENT);
                violations.forEach(out::println);
                out.println(violations.isEmpty() ? "Varianz < " + MAX_VARIANCE_PERCENT + " % bei allen Messungen"
                        : "Varianzgrenze verletzt");
                return violations.isEmpty() ? 0 : EXIT_REGRESSION;
            }
        } catch (IOException | RuntimeException ex) {
            out.println("Fehler: " + ex.getMessage());
            return EXIT_USAGE;
        }
        out.println("Aufruf: compare <profil.json> <baseline.json> [--strict] | update <profil.json> <baseline.json>"
                + " | variance <profil.json>");
        return EXIT_USAGE;
    }

    /**
     * Einstiegspunkt für Gradle ({@code perfGate}).
     *
     * @param args siehe {@link #runCli(String[], PrintStream)}
     */
    public static void main(String[] args) {
        System.exit(runCli(args, System.out));
    }
}
