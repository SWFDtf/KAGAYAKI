package de.swfdtf.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Findet den ersten divergierenden Tick zwischen zwei Referenzläufen ({@code #5499}). Meldet Tick und die erste
 * abweichende Variable, damit CI-Berichte die Ursache benennen.
 *
 * <p>Goldene Referenzdateien nutzen ein deterministisches UTF-8-Zeilenformat ({@value #GOLDEN_HEADER}).
 * Das eigentliche CI-Workflow-Gate und Referenzläufe auf Fremdplattformen liegen außerhalb dieser Klasse.</p>
 */
public final class StateHashDivergence {

    /** Formatkennung goldener Referenzdateien. */
    public static final String GOLDEN_HEADER = "KAGAYAKI-STATE-HASH-V1";

    /**
     * Erster Unterschied zwischen zwei Läufen.
     *
     * @param tick         Logik-Tick der ersten Abweichung
     * @param variable     erste abweichende Variable in alphabetischer Reihenfolge, {@code <hash>} wenn nur der
     *                     Tick-Hash abweicht
     * @param expectedHash Referenz-Hash
     * @param actualHash   Hash des aktuellen Laufs
     */
    public record Divergence(long tick, String variable, long expectedHash, long actualHash) {
    }

    /**
     * Aus einer Referenzdatei geladener Vergleichslauf.
     *
     * @param hashes    Referenz-Hashes pro Tick
     * @param variables Variablenzustand pro Tick (Name zu kanonischem Wert)
     */
    public record GoldenRun(long[] hashes, List<Map<String, String>> variables) {

        /** Validiert Längen und kopiert Array sowie Listen defensiv. */
        public GoldenRun {
            Objects.requireNonNull(hashes, "hashes");
            Objects.requireNonNull(variables, "variables");
            if (hashes.length != variables.size()) {
                throw new IllegalArgumentException("hashes und variables haben unterschiedliche Länge");
            }
            hashes = hashes.clone();
            List<Map<String, String>> copy = new ArrayList<>(variables.size());
            for (Map<String, String> vars : variables) {
                copy.add(Collections.unmodifiableMap(new TreeMap<>(Objects.requireNonNull(vars, "vars"))));
            }
            variables = Collections.unmodifiableList(copy);
        }

        /**
         * Liefert eine Kopie der Referenz-Hashes.
         *
         * @return Array der Hashes pro Tick
         */
        @Override
        public long[] hashes() {
            return hashes.clone();
        }
    }

    private StateHashDivergence() {
    }

    /**
     * Vergleicht Hash-Sequenzen und liefert die erste Abweichung.
     *
     * @param expectedHashes Hashes der Referenz pro Tick
     * @param actualHashes   Hashes des aktuellen Laufs pro Tick
     * @param expectedVars   Variablenzustand der Referenz pro Tick (Name zu kanonischem Wert)
     * @param actualVars     Variablenzustand des aktuellen Laufs pro Tick
     * @return erste Abweichung oder leer, wenn alle Ticks übereinstimmen
     * @throws IllegalArgumentException bei ungleich langen Eingaben
     */
    public static Optional<Divergence> firstDivergence(
            long[] expectedHashes,
            long[] actualHashes,
            List<Map<String, String>> expectedVars,
            List<Map<String, String>> actualVars) {
        if (expectedHashes.length != actualHashes.length
                || expectedHashes.length != expectedVars.size()
                || expectedHashes.length != actualVars.size()) {
            throw new IllegalArgumentException("Eingaben haben unterschiedliche Länge");
        }
        for (int tick = 0; tick < expectedHashes.length; tick++) {
            if (expectedHashes[tick] == actualHashes[tick]) {
                continue;
            }
            return Optional.of(new Divergence(
                    tick,
                    firstDifferingVariable(expectedVars.get(tick), actualVars.get(tick)),
                    expectedHashes[tick],
                    actualHashes[tick]));
        }
        return Optional.empty();
    }

    /**
     * Schreibt einen Referenzlauf deterministisch als UTF-8-Datei ({@value #GOLDEN_HEADER}).
     *
     * @param file      Zieldatei
     * @param hashes    Hashes pro Tick
     * @param variables Variablenzustand pro Tick
     * @throws IOException              wenn die Datei nicht geschrieben werden kann
     * @throws IllegalArgumentException bei ungleich langen Eingaben
     */
    public static void writeGolden(Path file, long[] hashes, List<Map<String, String>> variables) throws IOException {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(hashes, "hashes");
        Objects.requireNonNull(variables, "variables");
        if (hashes.length != variables.size()) {
            throw new IllegalArgumentException("hashes und variables haben unterschiedliche Länge");
        }
        StringBuilder out = new StringBuilder(GOLDEN_HEADER).append('\n');
        for (int tick = 0; tick < hashes.length; tick++) {
            out.append(tick).append('\t').append(Long.toUnsignedString(hashes[tick], 16)).append('\t');
            TreeMap<String, String> sorted = new TreeMap<>(Objects.requireNonNull(variables.get(tick), "vars"));
            boolean first = true;
            for (Map.Entry<String, String> entry : sorted.entrySet()) {
                if (!first) {
                    out.append(';');
                }
                first = false;
                out.append(escape(entry.getKey())).append('=').append(escape(entry.getValue()));
            }
            out.append('\n');
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Liest eine goldene Referenzdatei ({@value #GOLDEN_HEADER}).
     *
     * @param file Quelldatei
     * @return geladener Referenzlauf
     * @throws IOException bei Lesefehlern oder ungültigem Format
     */
    public static GoldenRun readGolden(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        List<String> lines = ScriptTextNormalizer.normalize(Files.readAllBytes(file)).lines().toList();
        if (lines.isEmpty() || !GOLDEN_HEADER.equals(lines.get(0))) {
            throw new IOException("Ungültiger Golden-Header in " + file);
        }
        List<Long> hashList = new ArrayList<>();
        List<Map<String, String>> varList = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\t", 3);
            if (parts.length < 2) {
                throw new IOException("Ungültige Golden-Zeile " + (i + 1) + " in " + file);
            }
            int expectedTick = hashList.size();
            int actualTick;
            long hash;
            try {
                actualTick = Integer.parseInt(parts[0]);
                hash = Long.parseUnsignedLong(parts[1], 16);
            } catch (NumberFormatException ex) {
                throw new IOException("Ungültige Zahl in Golden-Zeile " + (i + 1) + " in " + file, ex);
            }
            if (actualTick != expectedTick) {
                throw new IOException("Unerwarteter Tick " + actualTick + " statt " + expectedTick + " in " + file);
            }
            Map<String, String> vars = new LinkedHashMap<>();
            if (parts.length == 3 && !parts[2].isEmpty()) {
                for (String pair : parts[2].split(";")) {
                    int eq = pair.indexOf('=');
                    if (eq < 0) {
                        throw new IOException("Ungültiges Variablenpaar in Golden-Zeile " + (i + 1));
                    }
                    vars.put(unescape(pair.substring(0, eq)), unescape(pair.substring(eq + 1)));
                }
            }
            hashList.add(hash);
            varList.add(vars);
        }
        long[] hashes = new long[hashList.size()];
        for (int i = 0; i < hashes.length; i++) {
            hashes[i] = hashList.get(i);
        }
        return new GoldenRun(hashes, varList);
    }

    /**
     * Vergleicht einen aktuellen Lauf gegen eine goldene Referenzdatei.
     *
     * @param goldenFile  Pfad zur Referenzdatei
     * @param actualHashes Hashes des aktuellen Laufs
     * @param actualVars   Variablenzustand des aktuellen Laufs
     * @return erste Abweichung oder leer bei vollständiger Übereinstimmung
     * @throws IOException              bei Lese- oder Formatfehlern
     * @throws IllegalArgumentException bei ungleich langen Eingaben
     */
    public static Optional<Divergence> compareWithGolden(
            Path goldenFile,
            long[] actualHashes,
            List<Map<String, String>> actualVars) throws IOException {
        GoldenRun golden = readGolden(goldenFile);
        return firstDivergence(golden.hashes(), actualHashes, golden.variables(), actualVars);
    }

    /**
     * Formatiert eine Abweichung als einzeilige CI-Fehlermeldung mit Tick, Variable und Hashes.
     *
     * @param divergence gefundene Abweichung
     * @return formatierte Meldung
     */
    public static String formatReport(Divergence divergence) {
        Objects.requireNonNull(divergence, "divergence");
        return "State-Hash-Abweichung bei Tick " + divergence.tick()
                + " (Variable: " + divergence.variable()
                + ", erwartet: 0x" + Long.toUnsignedString(divergence.expectedHash(), 16)
                + ", ist: 0x" + Long.toUnsignedString(divergence.actualHash(), 16) + ")";
    }

    private static String firstDifferingVariable(Map<String, String> expected, Map<String, String> actual) {
        TreeSet<String> names = new TreeSet<>(expected.keySet());
        names.addAll(actual.keySet());
        for (String name : names) {
            if (!Objects.equals(expected.get(name), actual.get(name))) {
                return name;
            }
        }
        return "<hash>";
    }

    private static String escape(String value) {
        Objects.requireNonNull(value, "value");
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '=' -> out.append("\\e");
                case ';' -> out.append("\\s");
                case '\t' -> out.append("\\t");
                case '\r' -> out.append("\\r");
                case '\n' -> out.append("\\n");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    private static String unescape(String value) throws IOException {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c != '\\') {
                out.append(c);
                continue;
            }
            if (i + 1 >= value.length()) {
                throw new IOException("Unvollständige Escape-Sequenz in Golden-Datei");
            }
            char next = value.charAt(++i);
            switch (next) {
                case '\\' -> out.append('\\');
                case 'e' -> out.append('=');
                case 's' -> out.append(';');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                case 'n' -> out.append('\n');
                default -> throw new IOException("Unbekannte Escape-Sequenz: \\" + next);
            }
        }
        return out.toString();
    }
}
