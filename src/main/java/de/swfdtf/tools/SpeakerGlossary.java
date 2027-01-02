package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.util.Comparator;

/** Sprecherliste für Übersetzung und Synchron mit Lese- oder IPA-Hinweis ({@code #2788}). */
public final class SpeakerGlossary {

    private SpeakerGlossary() {
    }

    /**
     * Erzeugt eine CSV-Liste.
     *
     * @param project Projekt
     * @return Zeilen {@code id,name,reading}
     */
    public static String csv(VJavaAst.ProjectAst project) {
        StringBuilder out = new StringBuilder("id,name,reading\n");
        project.characters().values().stream().sorted(Comparator.comparing(VJavaAst.CharacterDef::id))
                .forEach(c -> out.append(cell(c.id())).append(',').append(cell(c.displayName())).append(',')
                        .append(cell(c.properties().getOrDefault("reading", ""))).append('\n'));
        return out.toString();
    }

    private static String cell(String value) {
        return value.contains(",") || value.contains("\"") ? '"' + value.replace("\"", "\"\"") + '"' : value;
    }
}
