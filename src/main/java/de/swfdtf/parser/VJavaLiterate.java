package de.swfdtf.parser;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Literate Programmierung ({@code #1165}): sammelt die {@code ```vjava}-Codeblöcke eines Markdown-Designdokuments
 * zu einem Modul und übersetzt es mit dem typisierten vJava-Kern.
 */
public final class VJavaLiterate {

    private static final Pattern FENCE = Pattern.compile("(?s)```vjava[^\\n]*\\n(.*?)```");

    private VJavaLiterate() {
    }

    /**
     * Liefert den zusammengeführten Modulquelltext aller {@code ```vjava}-Blöcke in Dokumentreihenfolge.
     *
     * @param markdown Markdown-Quelltext
     * @return Modulquelltext, leer wenn kein Block vorhanden ist
     */
    public static String extractModule(String markdown) {
        StringBuilder sb = new StringBuilder();
        Matcher m = FENCE.matcher(markdown);
        while (m.find()) {
            sb.append(m.group(1));
        }
        return sb.toString();
    }

    /**
     * Übersetzt den Modulquelltext aus einem Markdown-Dokument.
     *
     * @param fileName Dateiname für Diagnosen
     * @param markdown Markdown-Quelltext
     * @return geprüftes Modul
     */
    public static VJavaTypeChecker.Result compile(String fileName, String markdown) {
        return VJavaTypeChecker.checkSource(fileName, extractModule(markdown));
    }
}
