package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Speicherstand-Kompatibilitätsprüfung ({@code #5317}): warnt, wenn ein Label, das ein gespeicherter Rücksprungpunkt
 * noch braucht, verschwindet, etwa durch Umbenennen.
 *
 * <p>Die Prüfung vergleicht die Label-Mengen zweier Quellstände. Ein entferntes Label, das in
 * {@code savedLabels} steht, erzeugt eine Warnung mit einem Migrationsvorschlag: ein Brückenlabel mit dem alten Namen,
 * das zum wahrscheinlich neuen Label springt. Die Menge der gespeicherten Rücksprungpunkte liefert der Aufrufer,
 * etwa aus den Rahmen des Aufrufstapels in den Speicherständen; diese Klasse liest keine Speicherdateien.</p>
 */
final class SaveCompatChecker {

    /** Befundcode für ein entferntes, gespeichert referenziertes Label. */
    static final String CODE_LABEL_REMOVED = "SAVE_LABEL_REMOVED";

    private static final Pattern LABEL_PATTERN =
            Pattern.compile("^\\s*label\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*:", Pattern.MULTILINE);

    /**
     * Eine Kompatibilitätswarnung.
     *
     * @param code       Befundcode
     * @param label      das entfernte Label
     * @param message    Begründung
     * @param suggestion Migrationsvorschlag als vJava-Ausschnitt
     */
    record Warning(String code, String label, String message, String suggestion) {
    }

    private SaveCompatChecker() {
    }

    /**
     * Vergleicht zwei Stände eines Projekts.
     *
     * @param oldFiles    Dateien des bisherigen Stands (Pfad zu Quelltext)
     * @param newFiles    Dateien des neuen Stands
     * @param savedLabels Labels, die gespeicherte Rücksprungpunkte referenzieren
     * @return Warnungen in Label-Reihenfolge
     */
    static List<Warning> check(Map<String, String> oldFiles, Map<String, String> newFiles,
                               Set<String> savedLabels) {
        Objects.requireNonNull(oldFiles, "oldFiles must not be null");
        Objects.requireNonNull(newFiles, "newFiles must not be null");
        Objects.requireNonNull(savedLabels, "savedLabels must not be null");
        Set<String> oldLabels = labelsOf(oldFiles);
        Set<String> newLabels = labelsOf(newFiles);

        List<String> added = new ArrayList<>();
        for (String label : newLabels) {
            if (!oldLabels.contains(label)) {
                added.add(label);
            }
        }
        List<Warning> warnings = new ArrayList<>();
        for (String removed : oldLabels) {
            if (newLabels.contains(removed) || !savedLabels.contains(removed)) {
                continue;
            }
            String target = bestCandidate(removed, added);
            warnings.add(new Warning(CODE_LABEL_REMOVED, removed,
                    String.format(Locale.ROOT, "Label '%s' wird von einem gespeicherten Rücksprungpunkt "
                            + "verwendet; nach dem Entfernen lässt sich dieser Speicherstand nicht fortsetzen.",
                            removed),
                    migrationSuggestion(removed, target)));
        }
        return warnings;
    }

    /** Alle Label-Namen der Quellen, sortiert und ohne Dubletten. */
    static Set<String> labelsOf(Map<String, String> files) {
        Set<String> labels = new TreeSet<>();
        for (String source : files.values()) {
            Matcher matcher = LABEL_PATTERN.matcher(source);
            while (matcher.find()) {
                labels.add(matcher.group(1));
            }
        }
        return labels;
    }

    /** Neues Label mit dem längsten gemeinsamen Präfix; bei Gleichstand das alphabetisch erste. */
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

    private static String migrationSuggestion(String removed, String target) {
        if (target == null) {
            return String.format(Locale.ROOT, "label %s:\n    jump <neues_label>", removed);
        }
        return String.format(Locale.ROOT, "label %s:\n    jump %s", removed, target);
    }
}
