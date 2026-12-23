package de.swfdtf.tools;

import de.swfdtf.core.PlatformConfigMerger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Löst vererbbare Plattformprofile aus {@code profiles/*.toml} auf ({@code #5584}).
 *
 * <p>Jede Datei enthält Zeilen der Form {@code schluessel = "wert"}; Leerzeilen und {@code #}-Kommentare sind
 * erlaubt. Der optionale Schlüssel {@code extends} nennt ein Basisprofil im selben Verzeichnis. Das Profil
 * übernimmt dessen Werte und überschreibt nur die eigenen Schlüssel. Zyklen, fehlende Basisprofile und
 * ungültige Zeilen werden mit einer {@link IOException} abgewiesen.</p>
 */
public final class PlatformProfileResolver {

    /** Verzeichnis der Profildateien relativ zur Projektwurzel. */
    public static final String PROFILE_DIR = "profiles";

    /** Schlüssel, der das Basisprofil nennt; wird nicht in die Effektivwerte übernommen. */
    public static final String EXTENDS_KEY = "extends";

    private static final Pattern PROFILE_NAME = Pattern.compile("[A-Za-z0-9_-]+");
    private static final Pattern ENTRY = Pattern.compile(
            "([A-Za-z0-9_.-]+)\\s*=\\s*\"([^\"]*)\"\\s*(#.*)?");

    private final Path profileDir;

    /**
     * Erzeugt einen Auflöser für ein Projekt.
     *
     * @param projectRoot Projektwurzel, unterhalb derer {@code profiles/} liegt
     */
    public PlatformProfileResolver(Path projectRoot) {
        this.profileDir = Objects.requireNonNull(projectRoot, "projectRoot").resolve(PROFILE_DIR);
    }

    /**
     * Liefert die Effektivwerte eines Profils einschließlich aller geerbten Schlüssel.
     *
     * @param profile Profilname ohne Dateiendung, z. B. {@code steamdeck}
     * @return unveränderliche Werte ohne {@code extends}
     * @throws IOException bei fehlendem Profil, Zyklus, ungültigem Namen oder ungültiger Zeile
     */
    public Map<String, String> resolve(String profile) throws IOException {
        return resolve(profile, List.of());
    }

    private Map<String, String> resolve(String profile, List<String> chain) throws IOException {
        if (!PROFILE_NAME.matcher(profile).matches()) {
            throw new IOException("Ungültiger Profilname: " + profile);
        }
        if (chain.contains(profile)) {
            throw new IOException("Zyklus in extends: " + String.join(" -> ", chain) + " -> " + profile);
        }
        Path file = profileDir.resolve(profile + ".toml");
        if (!Files.isRegularFile(file)) {
            throw new IOException("Profil fehlt: " + file);
        }
        Map<String, String> own = parse(file, Files.readString(file, StandardCharsets.UTF_8));
        String parent = own.remove(EXTENDS_KEY);
        if (parent == null) {
            return Map.copyOf(own);
        }
        List<String> next = new ArrayList<>(chain);
        next.add(profile);
        return PlatformConfigMerger.effective(resolve(parent, next), Map.of(profile, own), profile);
    }

    private static Map<String, String> parse(Path file, String text) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            Matcher matcher = ENTRY.matcher(line);
            if (!matcher.matches()) {
                throw new IOException(file + ":" + (i + 1) + ": ungültige Zeile: " + line);
            }
            if (values.put(matcher.group(1), matcher.group(2)) != null) {
                throw new IOException(file + ":" + (i + 1) + ": Schlüssel doppelt: " + matcher.group(1));
            }
        }
        return values;
    }
}
