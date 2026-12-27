package de.swfdtf.parser;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sprachversions-Editionen einer {@code .vjava}-Datei ({@code #5335}).
 *
 * <p>Eine Datei erklärt ihre Edition in einer Kommentarzeile im Dateikopf (vor dem ersten Befehl), etwa
 * {@code // vJava-Edition: 1.1}. Fehlt die Angabe, gilt {@link #CURRENT}. Edition {@code 1.1} ist der heutige
 * Sprachstand: ihre Schlüsselwörter sind die bestehenden, daher wird eine so gekennzeichnete Datei unverändert
 * geparst. Weitere Editionen und Migrationshilfen sind in der Spezifikation noch nicht festgelegt; unbekannte
 * Editionen werden mit einem Parsefehler abgelehnt.</p>
 */
public enum LanguageEdition {

    /** vJava 1.1: heutiger Sprachstand mit den bestehenden Schlüsselwörtern. */
    V1_1("1.1");

    /** Edition für Dateien ohne Editionsangabe. */
    public static final LanguageEdition CURRENT = V1_1;

    private static final Pattern PRAGMA_PATTERN =
            Pattern.compile("^\\s*//\\s*vJava-Edition:\\s*(\\S+)\\s*$", Pattern.CASE_INSENSITIVE);

    private final String version;

    LanguageEdition(String version) {
        this.version = version;
    }

    /**
     * Liefert die Versionskennung dieser Edition.
     *
     * @return Versionskennung, z. B. {@code 1.1}
     */
    public String version() {
        return version;
    }

    /**
     * Sucht die Edition zu einer Versionskennung.
     *
     * @param version Versionskennung, z. B. {@code 1.1}
     * @return die Edition oder leer, wenn die Version unbekannt ist
     */
    public static Optional<LanguageEdition> ofVersion(String version) {
        Objects.requireNonNull(version, "version must not be null");
        for (LanguageEdition edition : values()) {
            if (edition.version.equals(version.trim())) {
                return Optional.of(edition);
            }
        }
        return Optional.empty();
    }

    /**
     * Liest die im Dateikopf angegebene Versionskennung aus. Nur Leerzeilen und Kommentarzeilen vor der ersten
     * Anweisung werden betrachtet.
     *
     * @param source Quelltext einer Datei
     * @return die angegebene Kennung oder leer, wenn der Kopf keine Angabe enthält
     */
    public static Optional<String> declaredVersion(String source) {
        Objects.requireNonNull(source, "source must not be null");
        for (String line : source.split("\\r\\n|\\r|\\n", -1)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (!trimmed.startsWith("//")) {
                return Optional.empty();
            }
            Matcher matcher = PRAGMA_PATTERN.matcher(line);
            if (matcher.matches()) {
                return Optional.of(matcher.group(1));
            }
        }
        return Optional.empty();
    }

    /**
     * Ermittelt die Edition einer Datei aus ihrem Kopf.
     *
     * @param source Quelltext einer Datei
     * @return die Edition der Datei; {@link #CURRENT}, wenn keine Angabe vorliegt
     * @throws IllegalArgumentException wenn die angegebene Version unbekannt ist
     */
    public static LanguageEdition of(String source) {
        Optional<String> declared = declaredVersion(source);
        if (declared.isEmpty()) {
            return CURRENT;
        }
        return ofVersion(declared.get()).orElseThrow(() -> new IllegalArgumentException(
                String.format(Locale.ROOT, "Unbekannte vJava-Edition: %s", declared.get())));
    }

    /**
     * Parst eine Datei unter Beachtung ihrer Edition. Ohne Angabe gilt {@link #CURRENT}.
     *
     * @param filePath logischer Pfad der Datei
     * @param source   Quelltext
     * @return geparster Dateibaum
     * @throws VJavaParseException wenn die Edition unbekannt ist oder das Parsen fehlschlägt
     */
    public static VJavaAst.ScriptFileAst parse(Path filePath, String source) {
        Objects.requireNonNull(filePath, "filePath must not be null");
        Objects.requireNonNull(source, "source must not be null");
        try {
            of(source);
        } catch (IllegalArgumentException unknown) {
            throw new VJavaParseException(filePath.toString().replace('\\', '/'), 1, unknown.getMessage());
        }
        return VJavaParser.parse(filePath, source);
    }
}
