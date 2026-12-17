package de.swfdtf.lsp;

import de.swfdtf.tools.VJavaScriptFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code formatting}, {@code rangeFormatting} und {@code onTypeFormatting} ({@code #5238}) auf Basis des
 * Engine-Formatters {@link VJavaScriptFormatter}. Der Formatter ändert nur Leerraum; seine Ausgabe wird
 * zeilenweise dem Original zugeordnet und in minimale Änderungen zerlegt. Bei Bereichsanfragen werden nur
 * Änderungen geliefert, die vollständig im Bereich liegen.
 */
public final class FormattingProvider {

    private final VJavaScriptFormatter formatter = new VJavaScriptFormatter();

    /** Erzeugt den Provider. */
    public FormattingProvider() {
    }

    /**
     * Formatiert das ganze Dokument.
     *
     * @param text Dokument
     * @return minimale Änderungen
     */
    public List<LspWorkspaceEdit.TextEdit> formatting(String text) {
        return rangeFormatting(text, 0, text.length());
    }

    /**
     * Formatiert einen Bereich.
     *
     * @param text  Dokument
     * @param start Bereichsbeginn (inklusiv)
     * @param end   Bereichsende (exklusiv)
     * @return Änderungen, die ausschließlich Zeichen in {@code [start, end)} betreffen
     */
    public List<LspWorkspaceEdit.TextEdit> rangeFormatting(String text, int start, int end) {
        List<String> source = lines(text);
        List<String> formatted = lines(formatter.format(text));
        List<LspWorkspaceEdit.TextEdit> out = new ArrayList<>();
        int offset = 0;
        int j = 0;
        for (String line : source) {
            String replacement = "";
            if (j < formatted.size() && key(line).equals(key(formatted.get(j)))) {
                replacement = formatted.get(j++);
            }
            add(out, offset, line, replacement, start, end, text.length());
            offset += line.length();
        }
        return out;
    }

    /**
     * {@code onTypeFormatting} nach einem Zeilenumbruch: formatiert die abgeschlossene Zeile.
     *
     * @param text   Dokument
     * @param offset Cursor direkt hinter dem Umbruch
     * @return Änderungen innerhalb der vorherigen Zeile
     */
    public List<LspWorkspaceEdit.TextEdit> onTypeFormatting(String text, int offset) {
        if (offset <= 0 || offset > text.length() || text.charAt(offset - 1) != '\n') {
            return List.of();
        }
        int lineStart = text.lastIndexOf('\n', offset - 2) + 1;
        return text.substring(lineStart, offset).isBlank() ? List.of() : rangeFormatting(text, lineStart, offset);
    }

    private static void add(List<LspWorkspaceEdit.TextEdit> out, int offset, String from, String to, int start,
                            int end, int length) {
        if (from.equals(to)) {
            return;
        }
        int prefix = 0;
        while (prefix < from.length() && prefix < to.length() && from.charAt(prefix) == to.charAt(prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < from.length() - prefix && suffix < to.length() - prefix
                && from.charAt(from.length() - 1 - suffix) == to.charAt(to.length() - 1 - suffix)) {
            suffix++;
        }
        int at = offset + prefix;
        int removed = from.length() - prefix - suffix;
        boolean inside = at >= start && at + removed <= end && (at < end || at == length && end == length);
        if (inside) {
            out.add(new LspWorkspaceEdit.TextEdit(at, removed, to.substring(prefix, to.length() - suffix)));
        }
    }

    private static List<String> lines(String text) {
        List<String> out = new ArrayList<>();
        int from = 0;
        while (from < text.length()) {
            int nl = text.indexOf('\n', from);
            int to = nl < 0 ? text.length() : nl + 1;
            out.add(text.substring(from, to));
            from = to;
        }
        return out;
    }

    private static String key(String line) {
        StringBuilder out = new StringBuilder(line.length());
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (!Character.isWhitespace(c) && c != '\uFEFF') {
                out.append(c);
            }
        }
        return out.toString();
    }
}
