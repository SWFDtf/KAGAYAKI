package de.swfdtf.platform;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Selbstbeschreibender Deskriptor eines Plattform-Plugins in der Community-Registry ({@code #5614}).
 *
 * <p>Das Format ist eine Textdatei mit {@code schlüssel=wert}-Zeilen: {@code id}, {@code name}, {@code version} und
 * {@code kinds} (kommagetrennte Namen aus {@link PlatformKind}). Unbekannte Schlüssel werden ignoriert, damit
 * spätere Versionen des Formats ältere Leser nicht brechen.</p>
 *
 * @param id      eindeutige Kennung aus Kleinbuchstaben, Ziffern, Punkt und Bindestrich
 * @param name    Anzeigename
 * @param version Version des Moduls
 * @param kinds   Plattformfamilien, für die das Modul gedacht ist; mindestens eine
 */
public record PlatformModuleDescriptor(String id, String name, String version, Set<PlatformKind> kinds) {

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9]+(?:[.-][a-z0-9]+)*");

    /**
     * Prüft die Felder und erzeugt eine unveränderliche Kopie der Plattformmenge.
     *
     * @throws NullPointerException     wenn ein Feld {@code null} ist
     * @throws IllegalArgumentException wenn die Kennung ungültig oder die Plattformmenge leer ist
     */
    public PlatformModuleDescriptor {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(kinds, "kinds");
        if (!isValidId(id)) {
            throw new IllegalArgumentException("Ungültige Modul-ID: " + id);
        }
        if (kinds.isEmpty()) {
            throw new IllegalArgumentException("Mindestens eine Plattformfamilie erforderlich");
        }
        kinds = Collections.unmodifiableSet(EnumSet.copyOf(kinds));
    }

    /**
     * Liest einen Deskriptor aus dem Textformat.
     *
     * @param text Dateiinhalt in UTF-8
     * @return geprüfter Deskriptor
     * @throws IllegalArgumentException wenn ein Pflichtschlüssel fehlt, eine Plattform unbekannt oder eine Zeile
     *                                  ohne {@code =} ist
     */
    public static PlatformModuleDescriptor parse(String text) {
        Map<String, String> values = new HashMap<>();
        for (String rawLine : text.split("\\R")) {
            String line = rawLine.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("Zeile ohne Schlüssel: " + line);
            }
            values.put(line.substring(0, eq).strip(), line.substring(eq + 1).strip());
        }
        EnumSet<PlatformKind> kinds = EnumSet.noneOf(PlatformKind.class);
        for (String token : required(values, "kinds").split(",")) {
            try {
                kinds.add(PlatformKind.valueOf(token.strip().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException unknown) {
                throw new IllegalArgumentException("Unbekannte Plattform: " + token.strip(), unknown);
            }
        }
        return new PlatformModuleDescriptor(required(values, "id"), required(values, "name"),
                required(values, "version"), kinds);
    }

    /**
     * Prüft, ob eine Kennung dem Muster für Modul-IDs entspricht. Die Prüfung schützt auch den Dateizugriff vor
     * Pfadausbrüchen.
     *
     * @param candidate Kandidat
     * @return {@code true}, wenn die Kennung gültig ist
     */
    static boolean isValidId(String candidate) {
        return candidate != null && ID_PATTERN.matcher(candidate).matches();
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Pflichtschlüssel fehlt: " + key);
        }
        return value;
    }
}
