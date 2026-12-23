package de.swfdtf.git;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conventional-Commits-Prüfung ({@code #1395}): erzwingt {@code typ(bereich): kurzbeschreibung} und schlägt
 * Bereichsnamen aus den geänderten Pfaden vor.
 */
public final class CommitMessageValidator {

    /** Maximale Länge der Kurzbeschreibung. */
    public static final int MAX_SUMMARY = 72;

    private static final Pattern HEADER = Pattern.compile("([a-z]+)\\(([a-z0-9][a-z0-9_-]*)\\): (\\S.*)");

    private CommitMessageValidator() {
    }

    /**
     * Prüft die Kopfzeile einer Commit-Nachricht.
     *
     * @param message vollständige Nachricht; nur die erste Zeile wird geprüft
     * @return Hilfetext bei Verstoß, sonst leer
     */
    public static Optional<String> validate(String message) {
        String header = message.lines().findFirst().orElse("").strip();
        Matcher m = HEADER.matcher(header);
        if (!m.matches()) {
            return Optional.of(help("Die Kopfzeile fehlt oder ist falsch formatiert."));
        }
        if (!GitController.ALLOWED_COMMIT_TYPES.contains(m.group(1))) {
            return Optional.of(help("Unbekannter Typ '" + m.group(1) + "'."));
        }
        if (m.group(3).length() > MAX_SUMMARY) {
            return Optional.of(help("Die Kurzbeschreibung ist länger als " + MAX_SUMMARY + " Zeichen."));
        }
        return Optional.empty();
    }

    /**
     * Schlägt Bereichsnamen vor: das übergeordnete Verzeichnis jedes geänderten Pfads in Kleinschreibung.
     *
     * @param changedPaths geänderte Pfade relativ zur Wurzel
     * @return sortierte, eindeutige Bereichsnamen
     */
    public static List<String> suggestScopes(List<String> changedPaths) {
        TreeSet<String> scopes = new TreeSet<>();
        for (String raw : changedPaths) {
            String[] parts = raw.replace('\\', '/').split("/");
            if (parts.length < 2) {
                continue;
            }
            String scope = parts[parts.length - 2].toLowerCase(Locale.ROOT);
            if (scope.matches("[a-z0-9][a-z0-9_-]*")) {
                scopes.add(scope);
            }
        }
        return List.copyOf(scopes);
    }

    private static String help(String problem) {
        return problem + " Erwartet: typ(bereich): kurzbeschreibung. Erlaubte Typen: "
                + String.join(", ", new TreeSet<>(GitController.ALLOWED_COMMIT_TYPES)) + ".";
    }
}
