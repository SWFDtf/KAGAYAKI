package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Feature-Gate für experimentelle vJava-Syntax ({@code #5419}).
 *
 * <p>Experimentelle Syntaxerweiterungen werden per Dateikopf aktiviert, etwa {@code #![feature(pipe)]}. Der Kopf
 * ist der Bereich vor der ersten Anweisung; nur dort wird die Angabe gelesen. Verwendet eine Datei ein
 * Experiment-Konstrukt, ohne das Feature zu aktivieren, meldet {@link #check(String)} eine Diagnose mit
 * Aktivierungshinweis. Strings und Zeilenkommentare werden beim Suchen übersprungen. Die Nutzung aktivierter
 * Features zählt {@link #usageCounts()} im Speicher mit.</p>
 *
 * <p>Die Klasse ist bewusst vom Parser entkoppelt: Aufrufer entscheiden, ob sie den Gate vor dem Parsen
 * ausführen. Die Zählung lebt nur im Arbeitsspeicher, eine Persistenz ist nicht vorgesehen.</p>
 */
public final class ExperimentalSyntaxGate {

    /** Diagnosecode: Konstrukt eines nicht aktivierten Features. */
    public static final String CODE_NOT_ENABLED = "EXPERIMENTAL_NOT_ENABLED";

    /** Diagnosecode: unbekannter Feature-Name im Dateikopf. */
    public static final String CODE_UNKNOWN_FEATURE = "EXPERIMENTAL_UNKNOWN_FEATURE";

    private static final Pattern FEATURE_ATTRIBUTE =
            Pattern.compile("^\\s*#!\\[feature\\(([^)]*)\\)]\\s*$");

    /**
     * Bekannte experimentelle Features.
     */
    public enum Feature {

        /** Pipe-Operator {@code |>}. */
        PIPE("pipe", Pattern.compile("\\|>"), "Pipe-Operator |>");

        private final String id;
        private final Pattern marker;
        private final String description;

        Feature(String id, Pattern marker, String description) {
            this.id = id;
            this.marker = marker;
            this.description = description;
        }

        /**
         * Liefert den Namen, unter dem das Feature im Dateikopf aktiviert wird.
         *
         * @return Feature-Name, z. B. {@code pipe}
         */
        public String id() {
            return id;
        }

        /**
         * Liefert das Muster, das das Konstrukt im Quelltext erkennt.
         *
         * @return Konstrukt-Muster
         */
        public Pattern marker() {
            return marker;
        }

        /**
         * Liefert eine kurze Beschreibung für Diagnosen.
         *
         * @return Beschreibung des Konstrukts
         */
        public String description() {
            return description;
        }

        /**
         * Sucht ein Feature über seinen Namen.
         *
         * @param id Feature-Name
         * @return das Feature oder leer, wenn der Name unbekannt ist
         */
        public static Optional<Feature> ofId(String id) {
            for (Feature feature : values()) {
                if (feature.id.equals(id)) {
                    return Optional.of(feature);
                }
            }
            return Optional.empty();
        }
    }

    /**
     * Eine Gate-Diagnose.
     *
     * @param code    maschinenlesbarer Diagnosecode
     * @param feature betroffenes Feature bzw. der unbekannte Name
     * @param line    1-basierte Zeile
     * @param message menschenlesbare Meldung mit Aktivierungshinweis
     */
    public record Diagnostic(String code, String feature, int line, String message) {
    }

    /**
     * Ergebnis einer Prüfung.
     *
     * @param enabled     im Dateikopf aktivierte, bekannte Features
     * @param diagnostics gefundene Diagnosen in Zeilenreihenfolge
     * @param usage       Anzahl der Konstrukte je aktiviertem Feature
     */
    public record Result(Set<String> enabled, List<Diagnostic> diagnostics, Map<String, Integer> usage) {

        /**
         * Erstellt ein Ergebnis mit unveränderlichen Kopien der Listen und Mengen.
         *
         * @param enabled     aktivierte Features
         * @param diagnostics Diagnosen
         * @param usage       Nutzungszählung
         */
        public Result {
            enabled = Collections.unmodifiableSet(new LinkedHashSet<>(enabled));
            diagnostics = List.copyOf(diagnostics);
            usage = Collections.unmodifiableMap(new TreeMap<>(usage));
        }

        /**
         * Prüft, ob keine Diagnose anfiel.
         *
         * @return {@code true}, wenn die Datei den Gate besteht
         */
        public boolean isClean() {
            return diagnostics.isEmpty();
        }
    }

    private final Map<String, Long> usageCounts = new TreeMap<>();

    /**
     * Erstellt einen Gate ohne gesammelte Nutzungsdaten.
     */
    public ExperimentalSyntaxGate() {
    }

    /**
     * Prüft einen Quelltext auf nicht aktivierte experimentelle Konstrukte.
     *
     * @param source Quelltext einer {@code .vjava}-Datei
     * @return Ergebnis mit Diagnosen und Nutzungszählung
     */
    public Result check(String source) {
        Objects.requireNonNull(source, "source must not be null");
        String[] lines = source.split("\\R", -1);
        Set<String> enabled = new LinkedHashSet<>();
        List<Diagnostic> diagnostics = new ArrayList<>();
        Map<String, Integer> usage = new TreeMap<>();

        readHeader(lines, enabled, diagnostics);
        for (String id : enabled) {
            usage.put(id, 0);
        }
        for (int index = 0; index < lines.length; index++) {
            String code = stripStringsAndComments(lines[index]);
            for (Feature feature : Feature.values()) {
                Matcher matcher = feature.marker().matcher(code);
                while (matcher.find()) {
                    if (enabled.contains(feature.id())) {
                        usage.merge(feature.id(), 1, Integer::sum);
                    } else {
                        diagnostics.add(notEnabled(feature, index + 1));
                    }
                }
            }
        }
        synchronized (this) {
            for (Map.Entry<String, Integer> entry : usage.entrySet()) {
                usageCounts.merge(entry.getKey(), (long) entry.getValue(), Long::sum);
            }
        }
        diagnostics.sort((a, b) -> Integer.compare(a.line(), b.line()));
        return new Result(enabled, diagnostics, usage);
    }

    /**
     * Liefert die über alle Prüfungen summierte Nutzung aktivierter Features.
     *
     * @return Kopie der Zählung je Feature-Name
     */
    public synchronized Map<String, Long> usageCounts() {
        return Collections.unmodifiableMap(new TreeMap<>(usageCounts));
    }

    private static void readHeader(String[] lines, Set<String> enabled, List<Diagnostic> diagnostics) {
        int index = 0;
        while (index < lines.length) {
            String trimmed = lines[index].trim();
            if (trimmed.isEmpty() || trimmed.startsWith("//")) {
                index++;
                continue;
            }
            Matcher attribute = FEATURE_ATTRIBUTE.matcher(lines[index]);
            if (!attribute.matches()) {
                return;
            }
            for (String name : attribute.group(1).split(",")) {
                String id = name.trim();
                if (id.isEmpty()) {
                    continue;
                }
                if (Feature.ofId(id).isPresent()) {
                    enabled.add(id);
                } else {
                    diagnostics.add(new Diagnostic(CODE_UNKNOWN_FEATURE, id, index + 1,
                            "Unbekanntes vJava-Feature '" + id + "' in #![feature(...)]. Bekannte Features: "
                                    + knownFeatureList() + "."));
                }
            }
            index++;
        }
    }

    private static Diagnostic notEnabled(Feature feature, int line) {
        return new Diagnostic(CODE_NOT_ENABLED, feature.id(), line,
                "Experimentelle Syntax (" + feature.description() + ") ist nicht aktiviert. "
                        + "Aktivierung im Dateikopf mit #![feature(" + feature.id() + ")].");
    }

    private static String knownFeatureList() {
        StringBuilder names = new StringBuilder();
        for (Feature feature : Feature.values()) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(feature.id());
        }
        return names.toString();
    }

    /**
     * Ersetzt Strings und Zeilenkommentare durch Leerzeichen, damit Spaltenpositionen erhalten bleiben.
     */
    private static String stripStringsAndComments(String line) {
        StringBuilder out = new StringBuilder(line.length());
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inString) {
                if (c == '\\' && i + 1 < line.length()) {
                    out.append("  ");
                    i++;
                    continue;
                }
                if (c == '"') {
                    inString = false;
                }
                out.append(' ');
            } else if (c == '"') {
                inString = true;
                out.append(' ');
            } else if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                break;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
