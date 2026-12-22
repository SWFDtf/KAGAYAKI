package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Dependency-CVE-Audit gegen einen Offline-Schwachstellenspiegel ({@code #3250}): prüft jede Komponente (JVM-Bibliothek
 * und LWJGL-Natives aus {@link CycloneDxSbomGenerator.Component}) gegen die Einträge des Spiegels und schlägt
 * deterministisch fehl, sobald eine Schwachstelle mit CVSS ab dem Schwellenwert (Standard {@value #DEFAULT_THRESHOLD})
 * ohne gültigen Suppression-Eintrag trifft.
 *
 * <p><b>Spiegelformat</b> ({@code kagayaki.cve-mirror/v1}): {@code {"schema": "...", "entries": [{"cve": "CVE-…",
 * "cvss": 9.8, "affected": [{"group": "…", "name": "…", "classifier": "", "versionStartIncluding": "…",
 * "versionStartExcluding": "…", "versionEndIncluding": "…", "versionEndExcluding": "…"}]}]}}. Ein leerer
 * {@code classifier} gilt für alle Classifier. Der Spiegel muss aus den NVD-Daten erzeugt werden; dieses Repository
 * bringt <em>keine</em> NVD-Daten mit.</p>
 *
 * <p><b>Suppressions</b> ({@code kagayaki.cve-suppressions/v1}): {@code {"suppressions": [{"cve": "…", "coordinate":
 * "group:name", "reason": "…", "expires": "2027-01-31"}]}}; ein Eintrag braucht eine nicht leere Begründung, ein
 * abgelaufenes Datum macht ihn wirkungslos.</p>
 *
 * <p>Eingaben aus Dateien gelten als nicht vertrauenswürdig: Größenlimit 64 MiB, kein Nachladen weiterer Dateien.</p>
 */
public final class DependencyCveAudit {

    /** Standard-CVSS-Schwellenwert. */
    public static final double DEFAULT_THRESHOLD = 7.0;
    /** Kennung des Spiegelformats. */
    public static final String MIRROR_SCHEMA = "kagayaki.cve-mirror/v1";
    /** Kennung des Suppression-Formats. */
    public static final String SUPPRESSION_SCHEMA = "kagayaki.cve-suppressions/v1";

    private static final long MAX_FILE_BYTES = 64L * 1024 * 1024;

    /**
     * Betroffene Komponente mit Versionsbereich.
     *
     * @param group          Maven-Gruppe
     * @param name           Artefaktname
     * @param classifier     Classifier oder leer für alle
     * @param startIncluding erste betroffene Version (einschließlich) oder {@code null}
     * @param startExcluding Untergrenze (ausschließlich) oder {@code null}
     * @param endIncluding   letzte betroffene Version (einschließlich) oder {@code null}
     * @param endExcluding   Obergrenze (ausschließlich) oder {@code null}
     */
    public record Affected(String group, String name, String classifier, String startIncluding,
                           String startExcluding, String endIncluding, String endExcluding) {

        /** Normalisiert den Classifier. */
        public Affected {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(name, "name");
            classifier = classifier == null ? "" : classifier;
        }

        boolean matches(CycloneDxSbomGenerator.Component c) {
            if (!group.equals(c.group()) || !name.equals(c.name())
                    || (!classifier.isEmpty() && !classifier.equals(c.classifier()))) {
                return false;
            }
            String v = c.version();
            return (startIncluding == null || compareVersions(v, startIncluding) >= 0)
                    && (startExcluding == null || compareVersions(v, startExcluding) > 0)
                    && (endIncluding == null || compareVersions(v, endIncluding) <= 0)
                    && (endExcluding == null || compareVersions(v, endExcluding) < 0);
        }
    }

    /**
     * Eintrag des Schwachstellenspiegels.
     *
     * @param cve      CVE-Kennung
     * @param cvss     CVSS-Basiswert {@code 0..10}
     * @param affected betroffene Komponenten
     */
    public record Vulnerability(String cve, double cvss, List<Affected> affected) {

        /** Prüft Kennung und Wertebereich. */
        public Vulnerability {
            Objects.requireNonNull(cve, "cve");
            if (!(cvss >= 0.0 && cvss <= 10.0)) {
                throw new IllegalArgumentException("CVSS außerhalb 0..10: " + cvss + " bei " + cve);
            }
            affected = List.copyOf(affected);
        }
    }

    /**
     * Dokumentierte Ausnahme.
     *
     * @param cve        CVE-Kennung
     * @param coordinate {@code group:name} der Komponente
     * @param reason     Begründung (nicht leer)
     * @param expires    letzter Gültigkeitstag oder {@code null} (unbefristet)
     */
    public record Suppression(String cve, String coordinate, String reason, LocalDate expires) {

        /** Prüft, dass eine Begründung vorhanden ist. */
        public Suppression {
            Objects.requireNonNull(cve, "cve");
            Objects.requireNonNull(coordinate, "coordinate");
            if (reason == null || reason.isBlank()) {
                throw new IllegalArgumentException("Suppression von " + cve + " braucht eine Begründung");
            }
        }
    }

    /**
     * Treffer einer Schwachstelle.
     *
     * @param cve        CVE-Kennung
     * @param cvss       CVSS-Basiswert
     * @param purl       Package-URL der Komponente
     * @param suppressed {@code true}, wenn ein gültiger Suppression-Eintrag besteht
     */
    public record Finding(String cve, double cvss, String purl, boolean suppressed) {
    }

    /**
     * Ergebnis des Audits.
     *
     * @param failing    Treffer über dem Schwellenwert ohne Suppression (Build schlägt fehl)
     * @param suppressed unterdrückte Treffer über dem Schwellenwert
     * @param belowLimit Treffer unter dem Schwellenwert (nur Hinweis)
     * @param checked    Zahl geprüfter Komponenten
     */
    public record Result(List<Finding> failing, List<Finding> suppressed, List<Finding> belowLimit, int checked) {

        /**
         * Ob der Build bestehen darf.
         *
         * @return {@code true} ohne ungedeckte Treffer
         */
        public boolean passed() {
            return failing.isEmpty();
        }
    }

    private DependencyCveAudit() {
    }

    /**
     * Führt den Audit aus. Die Reihenfolge der Treffer ist nach CVE und Package-URL sortiert, das Ergebnis hängt nur
     * von den Eingaben ab.
     *
     * @param components   Komponenten
     * @param mirror       Schwachstellenspiegel
     * @param suppressions Ausnahmen
     * @param threshold    CVSS-Schwellenwert (ab diesem Wert schlägt der Build fehl)
     * @param today        Stichtag für Suppression-Ablauf
     * @return Ergebnis
     */
    public static Result audit(List<CycloneDxSbomGenerator.Component> components, List<Vulnerability> mirror,
                               List<Suppression> suppressions, double threshold, LocalDate today) {
        List<Finding> failing = new ArrayList<>();
        List<Finding> suppressed = new ArrayList<>();
        List<Finding> below = new ArrayList<>();
        for (CycloneDxSbomGenerator.Component c : components) {
            for (Vulnerability v : mirror) {
                if (v.affected().stream().noneMatch(a -> a.matches(c))) {
                    continue;
                }
                boolean covered = suppressions.stream().anyMatch(s -> s.cve().equalsIgnoreCase(v.cve())
                        && s.coordinate().equals(c.group() + ":" + c.name())
                        && (s.expires() == null || !today.isAfter(s.expires())));
                if (v.cvss() < threshold) {
                    below.add(new Finding(v.cve(), v.cvss(), c.purl(), covered));
                } else if (covered) {
                    suppressed.add(new Finding(v.cve(), v.cvss(), c.purl(), true));
                } else {
                    failing.add(new Finding(v.cve(), v.cvss(), c.purl(), false));
                }
            }
        }
        Comparator<Finding> order = Comparator.comparing(Finding::cve).thenComparing(Finding::purl);
        failing.sort(order);
        suppressed.sort(order);
        below.sort(order);
        return new Result(List.copyOf(failing), List.copyOf(suppressed), List.copyOf(below), components.size());
    }

    /**
     * Liest den Schwachstellenspiegel.
     *
     * @param json JSON-Text im Format {@link #MIRROR_SCHEMA}
     * @return Einträge
     * @throws IllegalArgumentException bei falschem Schema oder ungültigen Werten
     */
    public static List<Vulnerability> parseMirror(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!MIRROR_SCHEMA.equals(string(root, "schema"))) {
            throw new IllegalArgumentException("Unbekanntes Spiegelschema: " + string(root, "schema"));
        }
        List<Vulnerability> out = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("entries")) {
            JsonObject o = e.getAsJsonObject();
            List<Affected> affected = new ArrayList<>();
            for (JsonElement a : o.getAsJsonArray("affected")) {
                JsonObject ao = a.getAsJsonObject();
                affected.add(new Affected(string(ao, "group"), string(ao, "name"), string(ao, "classifier"),
                        string(ao, "versionStartIncluding"), string(ao, "versionStartExcluding"),
                        string(ao, "versionEndIncluding"), string(ao, "versionEndExcluding")));
            }
            out.add(new Vulnerability(string(o, "cve"), o.get("cvss").getAsDouble(), affected));
        }
        return out;
    }

    /**
     * Liest die Suppressions.
     *
     * @param json JSON-Text im Format {@link #SUPPRESSION_SCHEMA}
     * @return Ausnahmen
     * @throws IllegalArgumentException bei falschem Schema, fehlender Begründung oder ungültigem Datum
     */
    public static List<Suppression> parseSuppressions(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!SUPPRESSION_SCHEMA.equals(string(root, "schema"))) {
            throw new IllegalArgumentException("Unbekanntes Suppression-Schema: " + string(root, "schema"));
        }
        JsonArray array = root.getAsJsonArray("suppressions");
        List<Suppression> out = new ArrayList<>();
        for (JsonElement e : array) {
            JsonObject o = e.getAsJsonObject();
            String expires = string(o, "expires");
            out.add(new Suppression(string(o, "cve"), string(o, "coordinate"), string(o, "reason"),
                    expires == null ? null : LocalDate.parse(expires)));
        }
        return out;
    }

    private static String string(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    /**
     * Vergleicht zwei Versionen numerisch segmentweise ({@code 2.10 > 2.9}); nichtnumerische Segmente werden
     * lexikographisch verglichen, fehlende Segmente zählen als {@code 0}.
     *
     * @param a erste Version
     * @param b zweite Version
     * @return negativ, {@code 0} oder positiv
     */
    public static int compareVersions(String a, String b) {
        String[] x = a.split("[.\\-_+]");
        String[] y = b.split("[.\\-_+]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            String p = i < x.length ? x[i] : "0";
            String q = i < y.length ? y[i] : "0";
            boolean numeric = p.matches("\\d{1,9}") && q.matches("\\d{1,9}");
            int c = numeric ? Integer.compare(Integer.parseInt(p), Integer.parseInt(q)) : p.compareTo(q);
            if (c != 0) {
                return c;
            }
        }
        return 0;
    }

    /**
     * Kommandozeile: {@code <mirror.json> <suppressions.json|-> <jar>...}. Exit-Code {@code 0} = bestanden,
     * {@code 2} = ungedeckte Schwachstelle, {@code 1} = Eingabefehler.
     *
     * @param args Argumente
     * @param out  Ausgabe
     * @param today Stichtag für Suppression-Ablauf
     * @return Exit-Code
     */
    public static int run(String[] args, PrintStream out, LocalDate today) {
        if (args.length < 3) {
            out.println("Aufruf: <mirror.json> <suppressions.json|-> <jar>...");
            return 1;
        }
        try {
            List<Vulnerability> mirror = parseMirror(readLimited(Path.of(args[0])));
            List<Suppression> suppressions = args[1].equals("-") ? List.of()
                    : parseSuppressions(readLimited(Path.of(args[1])));
            List<CycloneDxSbomGenerator.Component> components = new ArrayList<>();
            for (int i = 2; i < args.length; i++) {
                components.add(CycloneDxSbomGenerator.fromCacheJar(Path.of(args[i])));
            }
            Result result = audit(components, mirror, suppressions, DEFAULT_THRESHOLD, today);
            for (Finding f : result.failing()) {
                out.printf(Locale.ROOT, "FEHLER %s (CVSS %.1f) in %s ohne Suppression%n", f.cve(), f.cvss(), f.purl());
            }
            for (Finding f : result.suppressed()) {
                out.printf(Locale.ROOT, "unterdrückt %s (CVSS %.1f) in %s%n", f.cve(), f.cvss(), f.purl());
            }
            out.printf(Locale.ROOT, "%d Komponenten geprüft, %d Treffer ab CVSS %.1f ungedeckt%n", result.checked(),
                    result.failing().size(), DEFAULT_THRESHOLD);
            return result.passed() ? 0 : 2;
        } catch (IOException | RuntimeException e) {
            out.println("Eingabefehler: " + e.getMessage());
            return 1;
        }
    }

    private static String readLimited(Path file) throws IOException {
        if (Files.size(file) > MAX_FILE_BYTES) {
            throw new IOException("Datei zu groß: " + file);
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    /**
     * Einstieg für Gradle ({@code cveAudit}).
     *
     * @param args siehe {@link #run}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, LocalDate.now()));
    }
}
