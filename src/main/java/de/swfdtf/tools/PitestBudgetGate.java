package de.swfdtf.tools;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Paketweites Qualitäts-Gate für PITest-Mutationsberichte ({@code mutations.xml}, {@code #3227}).
 *
 * <p>Liest die Ergebnisse des PITest-Gradle-Plugins ({@code info.solidsoft.pitest}), aggregiert getötete
 * ({@code KILLED} und {@code TIMED_OUT}) gegen alle bewerteten Mutanten je Java-Paket und bricht mit
 * Exit-Code {@code 1} ab, sobald ein konfiguriertes Paket fehlt oder sein Budget unterschreitet. Zudem
 * bildet {@link #selectChangedTargets(List, List)} geänderte Quell- oder Testdateien für inkrementelle
 * PITest-Läufe auf Klassenfilter ab.</p>
 */
public final class PitestBudgetGate {

    /** Standardbudgets für den CI-Gate-Lauf: mindestens 85 % getötete Mutanten in {@code core} und {@code state}. */
    public static final Map<String, Double> DEFAULT_BUDGETS = Map.of(
            "de.swfdtf.core", 0.85,
            "de.swfdtf.state", 0.85
    );

    /** Exit-Code bei erfüllten Budgets. */
    public static final int EXIT_OK = 0;

    /** Exit-Code bei verfehltem Budget oder fehlendem Zielpaket. */
    public static final int EXIT_BUDGET_FAILED = 1;

    /** Exit-Code bei ungültigen Argumenten oder nicht lesbarem XML-Bericht. */
    public static final int EXIT_USAGE = 2;

    private static final Set<String> KILLED_STATUSES = Set.of("KILLED", "TIMED_OUT");
    private static final Set<String> EVALUATED_STATUSES = Set.of(
            "KILLED", "TIMED_OUT", "SURVIVED", "NO_COVERAGE");

    private PitestBudgetGate() {
    }

    /**
     * Aggregierte Mutationsstatistik eines Pakets.
     *
     * @param packageName Java-Paketname
     * @param killed      getötete Mutanten ({@code KILLED} oder {@code TIMED_OUT})
     * @param survived    überlebende Mutanten ({@code SURVIVED})
     * @param noCoverage  unabgedeckte Mutanten ({@code NO_COVERAGE})
     */
    public record PackageStats(String packageName, int killed, int survived, int noCoverage) {

        /**
         * Prüft Invarianten.
         *
         * @param packageName Java-Paketname
         * @param killed      getötete Mutanten
         * @param survived    überlebende Mutanten
         * @param noCoverage  unabgedeckte Mutanten
         */
        public PackageStats {
            Objects.requireNonNull(packageName, "packageName must not be null");
            if (killed < 0 || survived < 0 || noCoverage < 0) {
                throw new IllegalArgumentException("Mutation counts must be >= 0");
            }
        }

        /**
         * Gesamtzahl der bewerteten Mutanten.
         *
         * @return {@code killed + survived + noCoverage}
         */
        public int total() {
            return killed + survived + noCoverage;
        }

        /**
         * Anteil getöteter Mutanten im Intervall {@code [0.0, 1.0]}.
         *
         * @return Kill-Ratio ({@code 0.0} bei {@code total() == 0})
         */
        public double killRatio() {
            int total = total();
            return total == 0 ? 0.0 : (double) killed / total;
        }
    }

    /**
     * Gesamtergebnis einer Budgetprüfung.
     *
     * @param stats           Statistiken je gefundenem Paket
     * @param budgets         geforderte Mindest-Kill-Ratios je Paket
     * @param failingPackages Pakete, die fehlen oder ihr Budget unterschreiten
     */
    public record GateResult(Map<String, PackageStats> stats, Map<String, Double> budgets,
                             List<String> failingPackages) {

        /**
         * Erstellt unveränderliche Kopien.
         *
         * @param stats           Statistiken je Paket
         * @param budgets         geforderte Budgets
         * @param failingPackages verfehlte Pakete
         */
        public GateResult {
            stats = Collections.unmodifiableMap(new TreeMap<>(Objects.requireNonNull(stats, "stats")));
            budgets = Collections.unmodifiableMap(new TreeMap<>(Objects.requireNonNull(budgets, "budgets")));
            failingPackages = List.copyOf(Objects.requireNonNull(failingPackages, "failingPackages"));
        }

        /**
         * Liefert den Prozess-Exit-Code ({@code 0} bei Erfolg, {@code 1} bei Verstoß).
         *
         * @return Exit-Code
         */
        public int exitCode() {
            return failingPackages.isEmpty() ? EXIT_OK : EXIT_BUDGET_FAILED;
        }

        /**
         * Formatiert einen kompakten, menschenlesbaren Bericht.
         *
         * @return mehrzeilige Zusammenfassung
         */
        public String describe() {
            StringBuilder sb = new StringBuilder();
            sb.append("PITest-Budget-Gate: ")
                    .append(failingPackages.isEmpty() ? "BESTANDEN" : "FEHLGESCHLAGEN")
                    .append('\n');
            for (Map.Entry<String, Double> entry : budgets.entrySet()) {
                String pkg = entry.getKey();
                double required = entry.getValue();
                PackageStats s = stats.get(pkg);
                if (s == null || s.total() == 0) {
                    sb.append(String.format(Locale.ROOT, "  FAIL %-24s keine Mutanten (Ziel >= %.1f %%)%n",
                            pkg, required * 100.0));
                } else {
                    boolean ok = !failingPackages.contains(pkg);
                    sb.append(String.format(Locale.ROOT,
                            "  %s %-24s %3d/%3d = %5.1f %% (Ziel >= %.1f %%, survived=%d, noCoverage=%d)%n",
                            ok ? "OK  " : "FAIL", pkg, s.killed(), s.total(), s.killRatio() * 100.0,
                            required * 100.0, s.survived(), s.noCoverage()));
                }
            }
            return sb.toString();
        }
    }

    /**
     * Parst einen PITest-{@code mutations.xml}-Bericht und aggregiert die Ergebnisse je Paket.
     *
     * @param xmlFile Pfad zur {@code mutations.xml}
     * @return Statistiken je Paket
     * @throws IOException bei Lese- oder XML-Syntaxfehlern
     */
    public static Map<String, PackageStats> parseReport(Path xmlFile) throws IOException {
        Objects.requireNonNull(xmlFile, "xmlFile must not be null");
        try (InputStream in = Files.newInputStream(xmlFile)) {
            return parseReport(in);
        }
    }

    /**
     * Parst einen PITest-{@code mutations.xml}-Stream (XXE-gesichert) und aggregiert je Paket.
     *
     * @param input XML-Eingabestrom
     * @return Statistiken je Paket
     * @throws IOException bei Lese- oder XML-Syntaxfehlern
     */
    public static Map<String, PackageStats> parseReport(InputStream input) throws IOException {
        Objects.requireNonNull(input, "input must not be null");
        Document doc;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            doc = builder.parse(input);
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Ungültiger PITest-XML-Bericht: " + e.getMessage(), e);
        }

        Map<String, int[]> counters = new TreeMap<>();
        NodeList nodes = doc.getElementsByTagName("mutation");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element mutation = (Element) nodes.item(i);
            String status = mutation.getAttribute("status").trim().toUpperCase(Locale.ROOT);
            if (!EVALUATED_STATUSES.contains(status)) {
                continue;
            }
            NodeList classNodes = mutation.getElementsByTagName("mutatedClass");
            if (classNodes.getLength() == 0) {
                continue;
            }
            String className = classNodes.item(0).getTextContent().trim();
            String pkg = extractPackageName(className);
            int[] c = counters.computeIfAbsent(pkg, ignored -> new int[3]);
            if (KILLED_STATUSES.contains(status)) {
                c[0]++;
            } else if ("SURVIVED".equals(status)) {
                c[1]++;
            } else {
                c[2]++;
            }
        }

        Map<String, PackageStats> stats = new TreeMap<>();
        for (Map.Entry<String, int[]> entry : counters.entrySet()) {
            int[] c = entry.getValue();
            stats.put(entry.getKey(), new PackageStats(entry.getKey(), c[0], c[1], c[2]));
        }
        return stats;
    }

    /**
     * Prüft die aggregierten Paketstatistiken gegen die geforderten Mindest-Kill-Ratios.
     *
     * @param stats   Statistiken je Paket
     * @param budgets Mindest-Kill-Ratios im Bereich {@code [0.0, 1.0]}
     * @return Prüfergebnis mit Exit-Code und fehlgeschlagenen Paketen
     */
    public static GateResult evaluate(Map<String, PackageStats> stats, Map<String, Double> budgets) {
        Objects.requireNonNull(stats, "stats must not be null");
        Objects.requireNonNull(budgets, "budgets must not be null");
        List<String> failing = new ArrayList<>();
        for (Map.Entry<String, Double> entry : new TreeMap<>(budgets).entrySet()) {
            String pkg = entry.getKey();
            double required = entry.getValue();
            if (!Double.isFinite(required) || required < 0.0 || required > 1.0) {
                throw new IllegalArgumentException("Budget outside [0, 1] for " + pkg + ": " + required);
            }
            PackageStats s = stats.get(pkg);
            if (s == null || s.total() == 0 || s.killRatio() + 1e-12 < required) {
                failing.add(pkg);
            }
        }
        return new GateResult(stats, budgets, failing);
    }

    /**
     * Wählt für einen inkrementellen PITest-Lauf jene Klassen aus {@code configuredTargets} aus, deren
     * Quelldatei oder zugehöriger {@code *Test}-Name in {@code changedPaths} vorkommt.
     *
     * @param changedPaths      geänderte Repository-Pfade (z. B. aus {@code git diff --name-only})
     * @param configuredTargets konfigurierte vollqualifizierte Zielklassennamen
     * @return gefilterte, duplikatfreie Klassenliste in Konfigurationsreihenfolge
     */
    public static List<String> selectChangedTargets(List<String> changedPaths, List<String> configuredTargets) {
        Objects.requireNonNull(changedPaths, "changedPaths must not be null");
        Objects.requireNonNull(configuredTargets, "configuredTargets must not be null");
        Set<String> changedClasses = new LinkedHashSet<>();
        for (String raw : changedPaths) {
            String norm = raw.replace('\\', '/').trim();
            if (!norm.endsWith(".java")) {
                continue;
            }
            int idx = norm.indexOf("de/swfdtf/");
            if (idx < 0) {
                continue;
            }
            String fqcn = norm.substring(idx, norm.length() - ".java".length()).replace('/', '.');
            changedClasses.add(fqcn);
            if (fqcn.endsWith("Test")) {
                changedClasses.add(fqcn.substring(0, fqcn.length() - "Test".length()));
            }
        }
        List<String> selected = new ArrayList<>();
        for (String target : configuredTargets) {
            if (changedClasses.contains(target)) {
                selected.add(target);
            }
        }
        return selected;
    }

    /**
     * CI-Einstieg; beendet die JVM mit dem Ergebnis-Exit-Code.
     *
     * @param args {@code [--xml <pfad>] [--budget <paket>=<ratio>]...}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Führt die Budgetprüfung programmatisch aus.
     *
     * @param args Argumente ({@code --xml <pfad>}, {@code --budget <paket>=<ratio>})
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code ({@link #EXIT_OK}, {@link #EXIT_BUDGET_FAILED} oder {@link #EXIT_USAGE})
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Path xmlPath = Path.of("build/reports/pitest/mutations.xml");
        Map<String, Double> budgets = new LinkedHashMap<>();
        try {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if ("--xml".equals(arg) && i + 1 < args.length) {
                    xmlPath = Path.of(args[++i]);
                } else if ("--budget".equals(arg) && i + 1 < args.length) {
                    String spec = args[++i];
                    int eq = spec.indexOf('=');
                    if (eq <= 0 || eq == spec.length() - 1) {
                        err.println("Ungültiges Budget-Format (erwartet paket=ratio): " + spec);
                        return EXIT_USAGE;
                    }
                    budgets.put(spec.substring(0, eq).trim(), Double.parseDouble(spec.substring(eq + 1).trim()));
                } else {
                    err.println("Unbekannte Option: " + arg);
                    return EXIT_USAGE;
                }
            }
        } catch (NumberFormatException e) {
            err.println("Ungültiger Zahlenwert im Budget: " + e.getMessage());
            return EXIT_USAGE;
        }
        if (budgets.isEmpty()) {
            budgets.putAll(DEFAULT_BUDGETS);
        }
        if (!Files.isRegularFile(xmlPath)) {
            err.println("PITest-Bericht nicht gefunden: " + xmlPath.toAbsolutePath());
            return EXIT_USAGE;
        }
        try {
            Map<String, PackageStats> stats = parseReport(xmlPath);
            GateResult result = evaluate(stats, budgets);
            out.print(result.describe());
            return result.exitCode();
        } catch (IOException | IllegalArgumentException e) {
            err.println("Fehler bei PITest-Auswertung: " + e.getMessage());
            return EXIT_USAGE;
        }
    }

    private static String extractPackageName(String className) {
        String normalized = className;
        int inner = normalized.indexOf('$');
        if (inner >= 0) {
            normalized = normalized.substring(0, inner);
        }
        int lastDot = normalized.lastIndexOf('.');
        return lastDot < 0 ? "" : normalized.substring(0, lastDot);
    }
}
