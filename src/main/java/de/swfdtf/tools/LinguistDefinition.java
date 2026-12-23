package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * GitHub-Linguist-Sprachdefinition für vJava ({@code #5368}): Eintrag für {@code languages.yml} und
 * {@code .gitattributes}-Zeile.
 *
 * <p>GitHub erkennt eine neue Sprache erst, wenn der Eintrag in {@code github-linguist/linguist} übernommen wurde;
 * die {@code language_id} vergibt dort das Skript {@code script/update-ids} und fehlt deshalb hier.</p>
 */
public final class LinguistDefinition {

    /** Sprachname. */
    public static final String NAME = "vJava";
    /** Sprachfarbe in der GitHub-Statistik. */
    public static final String COLOR = "#2558d9";
    /** Dateiendung. */
    public static final String EXTENSION = ".vjava";
    /** Scope der TextMate-Grammatik. */
    public static final String TM_SCOPE = "source.vjava";

    private LinguistDefinition() {
    }

    /**
     * Eintrag für {@code lib/linguist/languages.yml}.
     *
     * @return YAML
     */
    public static String languagesYaml() {
        return NAME + ":\n"
                + "  type: programming\n"
                + "  color: \"" + COLOR + "\"\n"
                + "  extensions:\n"
                + "  - \"" + EXTENSION + "\"\n"
                + "  tm_scope: " + TM_SCOPE + "\n"
                + "  ace_mode: text\n";
    }

    /**
     * Zeile für {@code .gitattributes} eines Repositorys.
     *
     * @return Attributzeile
     */
    public static String gitattributesLine() {
        return "*" + EXTENSION + " linguist-language=" + NAME + " linguist-detectable\n";
    }

    /**
     * Schreibt {@code languages.yml} und {@code gitattributes} in ein Verzeichnis.
     *
     * @param dir Zielverzeichnis
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Path dir) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("languages.yml"), languagesYaml(), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("gitattributes"), gitattributesLine(), StandardCharsets.UTF_8);
    }
}
