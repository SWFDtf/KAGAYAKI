package de.swfdtf.tools;

import de.swfdtf.parser.InkJsonTranspiler;
import de.swfdtf.parser.YarnImporter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Gemeinsamer Import von Ink- und Yarn-Spinner-Skripten ({@code #5373}).
 *
 * <p>Wählt nach Dateiendung: {@code .yarn} → {@code YarnImporter}, {@code .ink.json} (kompiliert) →
 * {@code InkJsonTranspiler}, {@code .ink} (Quelltext) → {@code InkSourceTranslator}.</p>
 */
public final class NarrativeScriptImporter {

    /**
     * Importergebnis.
     *
     * @param vjava    erzeugtes Skript
     * @param warnings nicht abbildbare Konstrukte (leer bei verlustfreiem Import)
     */
    public record Result(String vjava, List<String> warnings) {
        /** Kopiert die Warnungen. */
        public Result {
            warnings = List.copyOf(warnings);
        }

        /**
         * Schreibt ein lauffähiges Projekt.
         *
         * @param target Projektverzeichnis
         * @param title  Titel
         */
        public void writeTo(Path target, String title) {
            ImportSupport.writeProject(target, title, Map.of("main.vjava", vjava));
        }
    }

    private NarrativeScriptImporter() {
    }

    /**
     * Konvertiert eine Geschichte.
     *
     * @param fileName Dateiname mit Endung {@code .ink}, {@code .ink.json} oder {@code .yarn}
     * @param source   Dateiinhalt
     * @return Ergebnis
     * @throws IllegalArgumentException bei unbekannter Endung oder Strukturfehlern
     */
    public static Result importScript(String fileName, String source) {
        String name = Objects.requireNonNull(fileName, "fileName").toLowerCase(Locale.ROOT);
        Objects.requireNonNull(source, "source");
        if (name.endsWith(".yarn")) {
            YarnImporter.Result yarn = YarnImporter.importYarn(source);
            return new Result(yarn.vjava(), yarn.warnings());
        }
        if (name.endsWith(".ink.json")) {
            InkJsonTranspiler.Result ink = InkJsonTranspiler.transpile(source);
            return new Result(ink.vjava(), ink.unsupported());
        }
        if (name.endsWith(".ink")) {
            List<String> warnings = new ArrayList<>();
            String vjava = InkSourceTranslator.translate(source, warnings);
            return new Result(vjava, warnings);
        }
        throw new IllegalArgumentException("Unbekanntes Format: " + fileName);
    }
}
