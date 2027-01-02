package de.swfdtf.lsp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/**
 * Speicherstand-Kompatibilitätsprüfung ({@code #5317}): warnt, wenn Änderungen an Labels oder Variablen bestehende
 * Spielstände ({@code .ksav}) ungültig machen würden, und liefert konkrete Migrationsvorschläge.
 *
 * <p>Liest echte GZIP-komprimierte JSON-{@code .ksav}-Spielstände direkt (ohne Paketzyklus zu {@code state}) und
 * sammelt aktive Labels, gespeicherte Rücksprungpunkte im {@code callStack} sowie gespeicherte Spielvariablen.</p>
 */
public final class SaveCompatChecker {

    /** Befundcode für ein entferntes, gespeichert referenziertes Label. */
    public static final String CODE_LABEL_REMOVED = "SAVE_LABEL_REMOVED";

    /** Befundcode für eine entfernte, in Spielständen gespeicherte Variable. */
    public static final String CODE_VARIABLE_REMOVED = "SAVE_VARIABLE_REMOVED";

    private static final Pattern LABEL_PATTERN =
            Pattern.compile("^\\s*label\\s+([A-Za-z_][A-Za-z0-9_.]*)\\s*:", Pattern.MULTILINE);
    private static final Pattern DEFAULT_VAR_PATTERN =
            Pattern.compile("^\\s*default\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*=", Pattern.MULTILINE);
    private static final Pattern ASSIGN_VAR_PATTERN =
            Pattern.compile("^\\s*\\$\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*(?:[+\\-*/]?=)", Pattern.MULTILINE);

    /**
     * Eine Kompatibilitätswarnung.
     *
     * @param code       Befundcode ({@value #CODE_LABEL_REMOVED} oder {@value #CODE_VARIABLE_REMOVED})
     * @param label      das entfernte Label bzw. der entfernte Variablenname
     * @param message    Begründung
     * @param suggestion Migrationsvorschlag als vJava-Ausschnitt
     */
    public record Warning(String code, String label, String message, String suggestion) {
    }

    /**
     * Aus {@code .ksav}-Dateien gelesene Referenzen auf Labels und Variablen.
     *
     * @param labels    referenzierte Labels (aktuelles Label und Rücksprungpunkte im {@code callStack})
     * @param variables gespeicherte Variablennamen
     */
    public record SaveReferences(Set<String> labels, Set<String> variables) {
        /**
         * Kopiert die Mengen unveränderlich und sortiert.
         *
         * @param labels    Label-Referenzen
         * @param variables Variablen-Referenzen
         */
        public SaveReferences {
            labels = Collections.unmodifiableSet(new TreeSet<>(labels));
            variables = Collections.unmodifiableSet(new TreeSet<>(variables));
        }
    }

    private SaveCompatChecker() {
    }

    /**
     * Vergleicht zwei Stände eines Projekts hinsichtlich gespeicherter Label-Rücksprungpunkte.
     *
     * @param oldFiles    Dateien des bisherigen Stands (Pfad zu Quelltext)
     * @param newFiles    Dateien des neuen Stands
     * @param savedLabels Labels, die gespeicherte Rücksprungpunkte referenzieren
     * @return Warnungen in Label-Reihenfolge
     */
    public static List<Warning> check(Map<String, String> oldFiles, Map<String, String> newFiles,
                                      Set<String> savedLabels) {
        Objects.requireNonNull(oldFiles, "oldFiles must not be null");
        Objects.requireNonNull(newFiles, "newFiles must not be null");
        Objects.requireNonNull(savedLabels, "savedLabels must not be null");
        return checkWithSaves(oldFiles, newFiles, new SaveReferences(savedLabels, Set.of()));
    }

    /**
     * Vergleicht zwei Projektstände gegen aus {@code .ksav}-Spielständen gelesene Label- und Variablenreferenzen.
     *
     * @param oldFiles Dateien des bisherigen Stands
     * @param newFiles Dateien des neuen Stands
     * @param saves    gespeicherte Referenzen aus {@link #readSaveDirectory(Path)} oder {@link #readSaveFile(Path)}
     * @return Warnungen für entfernte Labels und Variablen
     */
    public static List<Warning> checkWithSaves(Map<String, String> oldFiles, Map<String, String> newFiles,
                                               SaveReferences saves) {
        Objects.requireNonNull(oldFiles, "oldFiles must not be null");
        Objects.requireNonNull(newFiles, "newFiles must not be null");
        Objects.requireNonNull(saves, "saves must not be null");

        Set<String> oldLabels = labelsOf(oldFiles);
        Set<String> newLabels = labelsOf(newFiles);
        List<String> addedLabels = diffAdded(oldLabels, newLabels);

        List<Warning> warnings = new ArrayList<>();
        for (String removed : oldLabels) {
            if (newLabels.contains(removed) || !saves.labels().contains(removed)) {
                continue;
            }
            String target = bestCandidate(removed, addedLabels);
            warnings.add(new Warning(CODE_LABEL_REMOVED, removed,
                    String.format(Locale.ROOT, "Label '%s' wird von einem gespeicherten Rücksprungpunkt "
                            + "verwendet; nach dem Entfernen lässt sich dieser Speicherstand nicht fortsetzen.",
                            removed),
                    labelMigrationSuggestion(removed, target)));
        }

        Set<String> oldVars = variablesOf(oldFiles);
        Set<String> newVars = variablesOf(newFiles);
        List<String> addedVars = diffAdded(oldVars, newVars);

        for (String removed : oldVars) {
            if (newVars.contains(removed) || !saves.variables().contains(removed)) {
                continue;
            }
            String target = bestCandidate(removed, addedVars);
            warnings.add(new Warning(CODE_VARIABLE_REMOVED, removed,
                    String.format(Locale.ROOT, "Variable '%s' ist in bestehenden Spielständen gespeichert; "
                            + "nach dem Entfernen gehen gespeicherte Werte verloren.", removed),
                    variableMigrationSuggestion(removed, target)));
        }
        return warnings;
    }

    /**
     * Prüft den aktuellen Projektstand direkt gegen alle {@code .ksav}-Dateien in einem Speicherordner.
     *
     * @param currentFiles aktuelle Quelldateien (Pfad/URI zu Quelltext)
     * @param savesDir     Verzeichnis mit {@code .ksav}-Dateien
     * @return Warnungen für alle in Spielständen referenzierten, aber im Projekt fehlenden Labels und Variablen
     * @throws IOException bei Lesefehlern
     */
    public static List<Warning> checkWorkspaceAgainstSaves(Map<String, String> currentFiles, Path savesDir)
            throws IOException {
        Objects.requireNonNull(currentFiles, "currentFiles must not be null");
        SaveReferences saves = readSaveDirectory(savesDir);
        if (saves.labels().isEmpty() && saves.variables().isEmpty()) {
            return List.of();
        }
        Set<String> currentLabels = labelsOf(currentFiles);
        List<String> labelCandidates = new ArrayList<>(currentLabels);
        Set<String> currentVars = variablesOf(currentFiles);
        List<String> varCandidates = new ArrayList<>(currentVars);

        List<Warning> warnings = new ArrayList<>();
        for (String savedLabel : saves.labels()) {
            if (!currentLabels.contains(savedLabel)) {
                String target = bestCandidate(savedLabel, labelCandidates);
                warnings.add(new Warning(CODE_LABEL_REMOVED, savedLabel,
                        String.format(Locale.ROOT, "Label '%s' wird von einem gespeicherten Rücksprungpunkt "
                                + "verwendet, fehlt aber im aktuellen Projekt.", savedLabel),
                        labelMigrationSuggestion(savedLabel, target)));
            }
        }
        for (String savedVar : saves.variables()) {
            if (!currentVars.contains(savedVar)) {
                String target = bestCandidate(savedVar, varCandidates);
                warnings.add(new Warning(CODE_VARIABLE_REMOVED, savedVar,
                        String.format(Locale.ROOT, "Variable '%s' ist in einem Spielstand gespeichert, "
                                + "wird aber im aktuellen Projekt nicht mehr deklariert.", savedVar),
                        variableMigrationSuggestion(savedVar, target)));
            }
        }
        return warnings;
    }

    /**
     * Liest alle {@code .ksav}-Dateien eines Speicherordners aus.
     *
     * @param savesDir Speicherordner (darf fehlen)
     * @return vereinigte Label- und Variablenreferenzen
     * @throws IOException bei Lesefehlern
     */
    public static SaveReferences readSaveDirectory(Path savesDir) throws IOException {
        if (savesDir == null || !Files.isDirectory(savesDir)) {
            return new SaveReferences(Set.of(), Set.of());
        }
        Set<String> labels = new TreeSet<>();
        Set<String> variables = new TreeSet<>();
        try (Stream<Path> walk = Files.list(savesDir)) {
            List<Path> files = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".ksav"))
                    .sorted()
                    .toList();
            for (Path file : files) {
                SaveReferences refs = readSaveFile(file);
                labels.addAll(refs.labels());
                variables.addAll(refs.variables());
            }
        }
        return new SaveReferences(labels, variables);
    }

    /**
     * Liest eine einzelne {@code .ksav}-Datei (GZIP-komprimiertes JSON oder unkomprimiertes JSON).
     *
     * @param ksavFile Pfad zur Spielstanddatei
     * @return extrahierte Label- und Variablenreferenzen
     * @throws IOException bei Lese- oder Dekompressionsfehlern
     */
    public static SaveReferences readSaveFile(Path ksavFile) throws IOException {
        Objects.requireNonNull(ksavFile, "ksavFile must not be null");
        byte[] raw = Files.readAllBytes(ksavFile);
        String json = isGzip(raw) ? gunzipUtf8(raw) : new String(raw, StandardCharsets.UTF_8);
        JsonElement parsed = JsonParser.parseString(json);
        if (!parsed.isJsonObject()) {
            return new SaveReferences(Set.of(), Set.of());
        }
        JsonObject root = parsed.getAsJsonObject();
        Set<String> labels = new TreeSet<>();
        Set<String> variables = new TreeSet<>();

        if (root.has("metadata") && root.get("metadata").isJsonObject()) {
            addNonBlank(labels, root.getAsJsonObject("metadata").get("currentLabel"));
        }
        if (root.has("scriptPosition") && root.get("scriptPosition").isJsonObject()) {
            JsonObject pos = root.getAsJsonObject("scriptPosition");
            addNonBlank(labels, pos.get("currentLabel"));
            if (pos.has("callStack") && pos.get("callStack").isJsonArray()) {
                for (JsonElement frameEl : pos.getAsJsonArray("callStack")) {
                    if (frameEl.isJsonObject()) {
                        addNonBlank(labels, frameEl.getAsJsonObject().get("labelName"));
                    }
                }
            }
        }
        if (root.has("variables") && root.get("variables").isJsonObject()) {
            for (String key : root.getAsJsonObject("variables").keySet()) {
                if (!key.isBlank() && !key.startsWith("_")) {
                    variables.add(key);
                }
            }
        }
        return new SaveReferences(labels, variables);
    }

    /**
     * Alle Label-Namen der Quellen, sortiert und ohne Dubletten.
     *
     * @param files Dateien (Pfad/URI zu Quelltext)
     * @return sortierte Label-Menge
     */
    public static Set<String> labelsOf(Map<String, String> files) {
        Set<String> labels = new TreeSet<>();
        for (String source : files.values()) {
            Matcher matcher = LABEL_PATTERN.matcher(source);
            while (matcher.find()) {
                labels.add(matcher.group(1));
            }
        }
        return labels;
    }

    /**
     * Alle deklarierten oder zugewiesenen Spielvariablen ({@code default}/{@code $}) der Quellen.
     *
     * @param files Dateien (Pfad/URI zu Quelltext)
     * @return sortierte Variablenmenge
     */
    public static Set<String> variablesOf(Map<String, String> files) {
        Set<String> vars = new TreeSet<>();
        for (String source : files.values()) {
            Matcher defMatcher = DEFAULT_VAR_PATTERN.matcher(source);
            while (defMatcher.find()) {
                vars.add(defMatcher.group(1));
            }
            Matcher assignMatcher = ASSIGN_VAR_PATTERN.matcher(source);
            while (assignMatcher.find()) {
                vars.add(assignMatcher.group(1));
            }
        }
        return vars;
    }

    private static List<String> diffAdded(Set<String> oldSet, Set<String> newSet) {
        List<String> added = new ArrayList<>();
        for (String item : newSet) {
            if (!oldSet.contains(item)) {
                added.add(item);
            }
        }
        return added;
    }

    private static boolean isGzip(byte[] data) {
        return data.length >= 2 && (data[0] & 0xFF) == 0x1F && (data[1] & 0xFF) == 0x8B;
    }

    private static String gunzipUtf8(byte[] data) throws IOException {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(data));
             Reader reader = new InputStreamReader(gzip, StandardCharsets.UTF_8)) {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[4096];
            int read;
            while ((read = reader.read(buf)) >= 0) {
                sb.append(buf, 0, read);
            }
            return sb.toString();
        }
    }

    private static void addNonBlank(Set<String> target, JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String value = element.getAsString().trim();
            if (!value.isEmpty()) {
                target.add(value);
            }
        }
    }

    /** Neues Ziel mit dem längsten gemeinsamen Präfix; bei Gleichstand das alphabetisch erste. */
    private static String bestCandidate(String removed, List<String> added) {
        String best = null;
        int bestPrefix = -1;
        for (String candidate : new TreeSet<>(added)) {
            int prefix = commonPrefix(removed, candidate);
            if (prefix > bestPrefix) {
                best = candidate;
                bestPrefix = prefix;
            }
        }
        return best;
    }

    private static int commonPrefix(String a, String b) {
        int n = 0;
        while (n < a.length() && n < b.length() && a.charAt(n) == b.charAt(n)) {
            n++;
        }
        return n;
    }

    private static String labelMigrationSuggestion(String removed, String target) {
        if (target == null) {
            return String.format(Locale.ROOT, "label %s:\n    jump <neues_label>", removed);
        }
        return String.format(Locale.ROOT, "label %s:\n    jump %s", removed, target);
    }

    private static String variableMigrationSuggestion(String removed, String target) {
        if (target == null) {
            return String.format(Locale.ROOT, "default %s = null", removed);
        }
        return String.format(Locale.ROOT, "$ %s = %s", target, removed);
    }
}
