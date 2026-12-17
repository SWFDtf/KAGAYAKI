package de.swfdtf.lsp;

/**
 * Umrechnung zwischen LSP-Positionen (0-basierte Zeile, UTF-16-Code-Units als Spalte) und Zeichen-Offsets.
 */
final class LspPositions {

    private LspPositions() {
    }

    /**
     * Wandelt eine LSP-Position in einen Zeichen-Offset um. Spalten jenseits des Zeilenendes werden auf das Zeilenende
     * begrenzt, Zeilenenden ({@code \r\n}) zählen nicht zur Spalte.
     *
     * @param text      Dokumenttext
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return Offset im Text
     * @throws IllegalArgumentException wenn die Zeile hinter dem Textende liegt
     */
    static int offset(String text, int line, int character) {
        if (line < 0 || character < 0) {
            throw new IllegalArgumentException("Negative Position");
        }
        int off = 0;
        for (int l = 0; l < line; l++) {
            int nl = text.indexOf('\n', off);
            if (nl < 0) {
                throw new IllegalArgumentException("Zeile " + line + " liegt hinter dem Textende");
            }
            off = nl + 1;
        }
        int nl = text.indexOf('\n', off);
        int end = nl < 0 ? text.length() : nl;
        if (nl >= 0 && end > off && text.charAt(end - 1) == '\r') {
            end--;
        }
        return off + Math.min(character, end - off);
    }

    /**
     * Liefert die 0-basierte Zeile eines Offsets.
     *
     * @param text   Dokumenttext
     * @param offset Zeichen-Offset (0 bis Textlänge)
     * @return Zeilennummer
     */
    static int lineOf(String text, int offset) {
        int line = 0;
        for (int i = 0; i < offset && i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }
}
