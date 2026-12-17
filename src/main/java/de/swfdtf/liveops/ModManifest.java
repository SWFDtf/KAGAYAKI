package de.swfdtf.liveops;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mod-Manifest aus {@code mod.toml} ({@code #5826}).
 *
 * <p>Unterstützt wird die für Manifeste nötige TOML-Teilmenge: Kommentare ({@code #}), Tabellen {@code [name]},
 * Schlüssel {@code key = "string"}. Beispiel:
 * <pre>
 * id = "better_ui"
 * version = "1.2.0"
 * name = "Better UI"
 *
 * [dependencies]
 * core_pack = "&gt;=1.0.0, &lt;2.0.0"
 *
 * [conflicts]
 * old_ui = "*"
 * </pre>
 *
 * @param id Mod-ID ({@code [a-z][a-z0-9_-]*})
 * @param version Version
 * @param name Anzeigename (Standard: ID)
 * @param dependencies benötigte Mods mit Versionsbereich
 * @param conflicts unverträgliche Mods mit Versionsbereich
 * @param capabilities deklarierte Fähigkeiten ({@code capabilities = "net, fs.read"}); ohne Angabe keine
 * @param hooks überschriebene Hooks ({@code hooks = "on_start, on_save"})
 */
public record ModManifest(String id, Version version, String name, Map<String, VersionRange> dependencies,
                          Map<String, VersionRange> conflicts, Set<ModCapability> capabilities, Set<String> hooks) {

    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9_-]{0,63}");
    private static final Pattern KEY_VALUE = Pattern.compile("^([A-Za-z0-9_-]+)\\s*=\\s*\"([^\"\\\\]*)\"$");
    private static final Pattern TABLE = Pattern.compile("^\\[([A-Za-z0-9_-]+)]$");

    /**
     * Validiert und kopiert die Felder.
     *
     * @throws IllegalArgumentException bei ungültiger ID
     */
    public ModManifest {
        Objects.requireNonNull(version, "version");
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("ungültige Mod-ID: " + id);
        }
        name = name == null || name.isBlank() ? id : name;
        dependencies = Map.copyOf(dependencies);
        conflicts = Map.copyOf(conflicts);
        capabilities = Set.copyOf(capabilities);
        hooks = Set.copyOf(hooks);
    }

    /**
     * Manifest ohne Fähigkeiten und Hooks.
     *
     * @param id Mod-ID
     * @param version Version
     * @param name Anzeigename
     * @param dependencies Abhängigkeiten
     * @param conflicts Konflikte
     * @throws IllegalArgumentException bei ungültiger ID
     */
    public ModManifest(String id, Version version, String name, Map<String, VersionRange> dependencies,
                       Map<String, VersionRange> conflicts) {
        this(id, version, name, dependencies, conflicts, Set.of(), Set.of());
    }

    private static List<String> list(String value) {
        if (value == null) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (String item : value.split("[,\\s]+")) {
            if (!item.isEmpty()) {
                items.add(item);
            }
        }
        return items;
    }

    /**
     * Parst den Inhalt einer {@code mod.toml}.
     *
     * @param source Dateiname für Fehlermeldungen
     * @param toml Inhalt
     * @return Manifest
     * @throws ModManifestException bei Syntax- oder Inhaltsfehlern (mit Zeilennummer)
     */
    public static ModManifest parse(String source, String toml) throws ModManifestException {
        Map<String, String> root = new LinkedHashMap<>();
        Map<String, VersionRange> deps = new LinkedHashMap<>();
        Map<String, VersionRange> conflicts = new LinkedHashMap<>();
        String table = "";
        String[] lines = toml.split("\r?\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = stripComment(lines[i]).trim();
            int lineNo = i + 1;
            if (line.isEmpty()) {
                continue;
            }
            Matcher t = TABLE.matcher(line);
            if (t.matches()) {
                table = t.group(1);
                if (!table.equals("dependencies") && !table.equals("conflicts")) {
                    throw new ModManifestException(source + ":" + lineNo + ": unbekannte Tabelle [" + table + "]");
                }
                continue;
            }
            Matcher kv = KEY_VALUE.matcher(line);
            if (!kv.matches()) {
                throw new ModManifestException(source + ":" + lineNo
                        + ": erwartet 'schlüssel = \"wert\"' oder '[tabelle]', gefunden: " + line);
            }
            String key = kv.group(1);
            String value = kv.group(2);
            if (table.isEmpty()) {
                if (root.put(key, value) != null) {
                    throw new ModManifestException(source + ":" + lineNo + ": Schlüssel '" + key + "' doppelt");
                }
                continue;
            }
            VersionRange range;
            try {
                range = VersionRange.parse(value);
            } catch (IllegalArgumentException e) {
                throw new ModManifestException(source + ":" + lineNo + ": " + e.getMessage());
            }
            Map<String, VersionRange> target = table.equals("dependencies") ? deps : conflicts;
            if (target.put(key, range) != null) {
                throw new ModManifestException(source + ":" + lineNo + ": Eintrag '" + key + "' doppelt");
            }
        }
        String id = root.get("id");
        String version = root.get("version");
        if (id == null) {
            throw new ModManifestException(source + ": Pflichtfeld 'id' fehlt");
        }
        if (version == null) {
            throw new ModManifestException(source + ": Pflichtfeld 'version' fehlt");
        }
        try {
            Set<ModCapability> capabilities = new HashSet<>();
            for (String item : list(root.get("capabilities"))) {
                capabilities.add(ModCapability.fromId(item));
            }
            return new ModManifest(id, Version.parse(version), root.get("name"), deps, conflicts, capabilities,
                    new HashSet<>(list(root.get("hooks"))));
        } catch (IllegalArgumentException e) {
            throw new ModManifestException(source + ": " + e.getMessage());
        }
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

    /**
     * Semantische Version {@code major.minor.patch}.
     *
     * @param major Hauptversion
     * @param minor Nebenversion
     * @param patch Patch-Version
     */
    public record Version(int major, int minor, int patch) implements Comparable<Version> {

        private static final Pattern FORMAT = Pattern.compile("(\\d{1,9})\\.(\\d{1,9})\\.(\\d{1,9})");

        /**
         * Parst {@code x.y.z}.
         *
         * @param text Text
         * @return Version
         * @throws IllegalArgumentException bei ungültigem Format
         */
        public static Version parse(String text) {
            Matcher m = FORMAT.matcher(text.trim());
            if (!m.matches()) {
                throw new IllegalArgumentException("ungültige Version '" + text + "' (erwartet x.y.z)");
            }
            return new Version(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)));
        }

        @Override
        public int compareTo(Version o) {
            int c = Integer.compare(major, o.major);
            if (c == 0) {
                c = Integer.compare(minor, o.minor);
            }
            return c == 0 ? Integer.compare(patch, o.patch) : c;
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch;
        }
    }

    /**
     * Versionsbereich als Konjunktion von Bedingungen ({@code *}, {@code =}, {@code >=}, {@code >}, {@code <=},
     * {@code <}, {@code ^}, {@code ~}), durch Komma oder Leerzeichen getrennt.
     *
     * @param text Originaltext (für Meldungen)
     * @param bounds Bedingungen (leer = beliebig)
     */
    public record VersionRange(String text, List<Bound> bounds) {

        /**
         * Kopiert die Bedingungen.
         */
        public VersionRange {
            bounds = List.copyOf(bounds);
        }

        /**
         * Eine einzelne Vergleichsbedingung.
         *
         * @param op Operator ({@code =}, {@code >=}, {@code >}, {@code <=}, {@code <})
         * @param version Vergleichsversion
         */
        public record Bound(String op, Version version) {
        }

        /**
         * Parst einen Versionsbereich.
         *
         * @param text Text, z. B. {@code ">=1.0.0, <2.0.0"} oder {@code "^1.2.0"}
         * @return Bereich
         * @throws IllegalArgumentException bei ungültiger Syntax
         */
        public static VersionRange parse(String text) {
            List<Bound> bounds = new ArrayList<>();
            String trimmed = text.trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("leerer Versionsbereich");
            }
            for (String part : trimmed.split("[,\\s]+")) {
                if (part.isEmpty() || part.equals("*")) {
                    continue;
                }
                String op;
                if (part.startsWith(">=") || part.startsWith("<=")) {
                    op = part.substring(0, 2);
                } else if (part.startsWith(">") || part.startsWith("<") || part.startsWith("=")
                        || part.startsWith("^") || part.startsWith("~")) {
                    op = part.substring(0, 1);
                } else {
                    op = "=";
                }
                Version v = Version.parse(part.substring(op.equals("=") && !part.startsWith("=") ? 0 : op.length()));
                switch (op) {
                    case "^" -> {
                        bounds.add(new Bound(">=", v));
                        bounds.add(new Bound("<", v.major() > 0 ? new Version(v.major() + 1, 0, 0)
                                : new Version(0, v.minor() + 1, 0)));
                    }
                    case "~" -> {
                        bounds.add(new Bound(">=", v));
                        bounds.add(new Bound("<", new Version(v.major(), v.minor() + 1, 0)));
                    }
                    default -> bounds.add(new Bound(op, v));
                }
            }
            return new VersionRange(trimmed, bounds);
        }

        /**
         * Prüft, ob eine Version im Bereich liegt.
         *
         * @param v Version
         * @return {@code true}, wenn alle Bedingungen erfüllt sind
         */
        public boolean matches(Version v) {
            for (Bound b : bounds) {
                int c = v.compareTo(b.version());
                boolean ok = switch (b.op()) {
                    case "=" -> c == 0;
                    case ">=" -> c >= 0;
                    case ">" -> c > 0;
                    case "<=" -> c <= 0;
                    case "<" -> c < 0;
                    default -> false;
                };
                if (!ok) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public String toString() {
            return text;
        }
    }
}
