package de.swfdtf.parser;

/**
 * Löst {@code """…"""}-Heredocs vor dem Lexen in einzeilige Literale auf ({@code #1073}): der Inhalt ist roh (keine
 * Escapes), die gemeinsame Einrückung wird entfernt, die Zeilenzahl bleibt durch Leerzeilen erhalten.
 */
final class VJavaHeredoc {

    private static final String QUOTES = "\"\"\"";

    private VJavaHeredoc() {
    }

    static String expand(String source, String sourceFile, int firstLine) {
        if (!source.contains(QUOTES)) {
            return source;
        }
        String text = source.replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder out = new StringBuilder(text.length());
        int line = firstLine;
        int pending = 0;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '#' || (c == '/' && text.startsWith("//", i))) {
                int end = text.indexOf('\n', i);
                end = end < 0 ? text.length() : end;
                out.append(text, i, end);
                i = end;
            } else if (text.startsWith(QUOTES, i)) {
                int end = text.indexOf(QUOTES, i + 3);
                if (end < 0) {
                    throw new VJavaParseException(sourceFile, line, "Nicht geschlossenes \"\"\"-Literal");
                }
                String raw = text.substring(i + 3, end);
                int newlines = (int) raw.chars().filter(ch -> ch == '\n').count();
                out.append('"').append(dedent(raw).replace("\\", "\\\\").replace("\"", "\\\"")
                        .replace("\n", "\\n")).append('"');
                pending += newlines;
                line += newlines;
                i = end + 3;
            } else if (c == '"') {
                int end = i + 1;
                while (end < text.length() && text.charAt(end) != '"' && text.charAt(end) != '\n') {
                    end += text.charAt(end) == '\\' ? 2 : 1;
                }
                end = Math.min(text.length(), end < text.length() && text.charAt(end) == '"' ? end + 1 : end);
                out.append(text, i, end);
                i = end;
            } else {
                out.append(c);
                i++;
                if (c == '\n') {
                    line++;
                    out.append("\n".repeat(pending));
                    pending = 0;
                }
            }
        }
        return out.toString();
    }

    /** Entfernt die erste Leerzeile, die Schlusszeile und die gemeinsame Einrückung. */
    private static String dedent(String raw) {
        String[] lines = raw.split("\n", -1);
        if (lines.length == 1) {
            return raw;
        }
        int from = lines[0].isBlank() ? 1 : 0;
        boolean closingOwnLine = lines[lines.length - 1].isBlank();
        int indent = closingOwnLine ? lines[lines.length - 1].length() : Integer.MAX_VALUE;
        int to = closingOwnLine ? lines.length - 1 : lines.length;
        for (int k = from; k < to; k++) {
            if (!lines[k].isBlank()) {
                indent = Math.min(indent, lines[k].length() - lines[k].stripLeading().length());
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int k = from; k < to; k++) {
            if (k > from) {
                sb.append('\n');
            }
            sb.append(lines[k].length() >= indent ? lines[k].substring(indent) : "");
        }
        return sb.toString();
    }
}
