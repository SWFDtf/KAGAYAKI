package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Stabile Java-Oberfläche für Drittwerkzeuge: Formatieren, Parsen und Syntaxprüfung von {@code .vjava}-Quelltext
 * ({@code #5345}).
 *
 * <p>Die Klasse bündelt die bestehenden Bausteine {@link VJavaFormatter} und {@link VJavaParser} unter einem
 * kleinen, fest benannten Vertrag. Die Version folgt Semantic Versioning ({@link #API_VERSION}): Methoden dürfen
 * in Minor-Versionen nur hinzukommen; das Entfernen oder Ändern einer Signatur ist ein Breaking-Change und
 * erfordert eine Major-Version. Die Einhaltung prüft {@code VJavaCompilerApiTest} gegen eine eingecheckte
 * Signatur-Basislinie.</p>
 */
public final class VJavaCompilerApi {

    /** Version der öffentlichen API nach Semantic Versioning. */
    public static final SemVer.Version API_VERSION = SemVer.Version.parse("1.0.0");

    private VJavaCompilerApi() {
    }

    /**
     * Formatiert {@code .vjava}-Quelltext mit der Standardkonfiguration {@link FormatterConfig#DEFAULTS}.
     *
     * @param source Quelltext
     * @return formatierter Quelltext (idempotent)
     * @throws NullPointerException wenn {@code source} {@code null} ist
     */
    public static String format(String source) {
        return format(source, FormatterConfig.DEFAULTS);
    }

    /**
     * Formatiert {@code .vjava}-Quelltext mit einer expliziten Konfiguration.
     *
     * @param source Quelltext
     * @param config Formatierungsoptionen
     * @return formatierter Quelltext (idempotent)
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static String format(String source, FormatterConfig config) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(config, "config");
        return VJavaFormatter.format(source, config);
    }

    /**
     * Parst {@code .vjava}-Quelltext zu einem Syntaxbaum.
     *
     * @param file   Pfad der Datei (nur für Diagnosen)
     * @param source Quelltext
     * @return geparster Skript-Baum
     * @throws VJavaParseException bei Lex- oder Syntaxfehlern
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static VJavaAst.ScriptFileAst parse(Path file, String source) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(source, "source");
        return VJavaParser.parse(file, source);
    }

    /**
     * Liefert die Syntaxfehler eines Quelltexts, ohne eine Ausnahme zu werfen.
     *
     * @param file   Pfad der Datei (nur für Diagnosen)
     * @param source Quelltext
     * @return Liste der Fehlermeldungen; leer, wenn der Quelltext syntaktisch gültig ist
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static List<String> syntaxErrors(Path file, String source) {
        try {
            parse(file, source);
            return List.of();
        } catch (VJavaParseException e) {
            return List.of(String.valueOf(e.getMessage()));
        }
    }
}
