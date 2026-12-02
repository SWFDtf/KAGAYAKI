package de.swfdtf.platform;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Erzeugt und validiert {@code .itch.toml}-Manifeste für den itch.io-Launcher ({@code #2838}). Unterstützt wird die
 * für {@code [[actions]]} nötige TOML-Teilmenge (Tabellen-Arrays, Strings, Booleans, String-Arrays, Kommentare).
 * Validierung vor dem Upload: mindestens eine Action, je Action {@code name} und relativer {@code path} (ohne
 * {@code ..}, nicht absolut, existiert im Build-Ordner, falls angegeben), eindeutige Namen, bekannte
 * {@code platform}-Werte, {@code sandbox} als Boolean, {@code args} als String-Array.
 */
public final class ItchManifest {

    /** Dateiname des Manifests. */
    public static final String FILE_NAME = ".itch.toml";

    private static final Set<String> PLATFORMS = Set.of("windows", "linux", "osx");
    private static final Set<String> KEYS = Set.of("name", "path", "platform", "args", "sandbox", "scope", "icon",
            "console", "locales");

    private ItchManifest() {
    }

    /**
     * Erzeugt ein Manifest mit der Action {@code play}.
     *
     * @param channel    Ziel-Channel
     * @param launchPath relativer Pfad der Startdatei im Build-Ordner ({@code .exe}, {@code .app}, ausführbare Datei)
     * @return TOML-Text
     * @throws IllegalArgumentException wenn der Pfad absolut ist, {@code ..} enthält oder Anführungszeichen nutzt
     */
    public static String generate(ItchChannel channel, String launchPath) {
        if (launchPath == null || launchPath.isBlank() || launchPath.startsWith("/") || launchPath.contains("..")
                || launchPath.contains("\"") || launchPath.contains("\\") || launchPath.matches("^[A-Za-z]:.*")) {
            throw new IllegalArgumentException("Ungültiger Startpfad: " + launchPath);
        }
        return "# Von KAGAYAKI erzeugt (itch.io-Launcher-Manifest)\n"
                + "[[actions]]\n"
                + "name = \"play\"\n"
                + "path = \"" + launchPath + "\"\n"
                + "platform = \"" + channel.platform() + "\"\n";
    }

    /**
     * Validiert ein Manifest.
     *
     * @param toml     Manifest-Text
     * @param buildDir Build-Ordner zur Existenzprüfung der Pfade oder {@code null}
     * @return Liste der Fehler (leer = gültig)
     */
    public static List<String> validate(String toml, Path buildDir) {
        List<String> errors = new ArrayList<>();
        List<java.util.Map<String, String>> actions = new ArrayList<>();
        java.util.Map<String, String> current = null;
        String[] lines = toml.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = stripComment(lines[i]).trim();
            String where = "Zeile " + (i + 1) + ": ";
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[")) {
                if (line.equals("[[actions]]")) {
                    current = new java.util.LinkedHashMap<>();
                    actions.add(current);
                } else {
                    errors.add(where + "unbekannte Tabelle " + line);
                    current = null;
                }
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                errors.add(where + "erwartet 'schlüssel = wert'");
                continue;
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if (current == null) {
                errors.add(where + "Schlüssel '" + key + "' außerhalb von [[actions]]");
            } else if (!KEYS.contains(key)) {
                errors.add(where + "unbekannter Schlüssel '" + key + "'");
            } else if (current.containsKey(key)) {
                errors.add(where + "doppelter Schlüssel '" + key + "'");
            } else {
                String problem = checkValue(key, value);
                if (problem != null) {
                    errors.add(where + problem);
                }
                current.put(key, value);
            }
        }
        if (actions.isEmpty()) {
            errors.add("mindestens eine [[actions]]-Tabelle erforderlich");
        }
        Set<String> names = new HashSet<>();
        for (int n = 0; n < actions.size(); n++) {
            java.util.Map<String, String> action = actions.get(n);
            String label = "actions[" + n + "]: ";
            String name = unquote(action.get("name"));
            String path = unquote(action.get("path"));
            if (name == null || name.isBlank()) {
                errors.add(label + "name fehlt");
            } else if (!names.add(name)) {
                errors.add(label + "doppelter name '" + name + "'");
            }
            if (path == null || path.isBlank()) {
                errors.add(label + "path fehlt");
            } else if (path.startsWith("/") || path.contains("..") || path.matches("^[A-Za-z]:.*")) {
                errors.add(label + "path muss relativ sein: " + path);
            } else if (buildDir != null && !Files.exists(buildDir.resolve(path))) {
                errors.add(label + "path existiert nicht im Build-Ordner: " + path);
            }
            String platform = unquote(action.get("platform"));
            if (action.containsKey("platform") && !PLATFORMS.contains(platform)) {
                errors.add(label + "unbekannte platform '" + platform + "'");
            }
        }
        return List.copyOf(errors);
    }

    private static String checkValue(String key, String value) {
        boolean isString = value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")
                && value.indexOf('"', 1) == value.length() - 1;
        return switch (key) {
            case "sandbox", "console" -> value.equals("true") || value.equals("false") ? null
                    : key + " muss true oder false sein";
            case "args", "locales" -> value.startsWith("[") && value.endsWith("]") ? null
                    : key + " muss ein Array sein";
            default -> isString ? null : key + " muss ein String in Anführungszeichen sein";
        };
    }

    private static String unquote(String value) {
        if (value != null && value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static String stripComment(String line) {
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inString = !inString;
            } else if (c == '#' && !inString) {
                return line.substring(0, i);
            }
        }
        return line;
    }
}
