package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Lexer mit kontextabhängigen Modi für eingebettete Sprachen ({@code #5299}).
 *
 * <p>Der Lexer wechselt je nach Position zwischen sechs Modi:</p>
 * <ul>
 *   <li>{@link Mode#CODE}: vJava-Code (Wörter, Zahlen, Operatoren, Kommentare);</li>
 *   <li>{@link Mode#STRING}: Text in <code>"…"</code> bzw. <code>'…'</code>;</li>
 *   <li>{@link Mode#INTERPOLATION}: Ausdruck in {@code [ … ]} innerhalb eines Strings; darin sind weitere
 *       Strings und damit weitere Interpolationen beliebig tief verschachtelt;</li>
 *   <li>{@link Mode#MARKUP}: Inline-Tag <code>{b}</code>, <code>{color=#f00}</code> innerhalb eines Strings,
 *       dessen Wert selbst Interpolationen enthalten darf;</li>
 *   <li>{@link Mode#JAVA}: Block <code>@-&gt;{ … }&lt;&lt;</code>; Java-Strings, -Zeichen und -Kommentare werden
 *       übersprungen, damit ein <code>}&lt;&lt;</code> darin den Block nicht beendet;</li>
 *   <li>{@link Mode#GLSL}: in Java eingebetteter Shader-Text, nämlich ein String bzw. Textblock direkt nach
 *       <code>/*glsl*&#47;</code> oder mit Inhalt, der mit {@code #version} beginnt.</li>
 * </ul>
 *
 * <p>Die Tokens sind verlustfrei: ihre Texte ergeben aneinandergereiht die Eingabe. Fehler (offener String,
 * offene Interpolation, offener Java-Block) werden als {@link LexError} mit Position gemeldet; der Lexer kehrt
 * danach am Zeilenende in den Modus {@link Mode#CODE} zurück.</p>
 */
public final class ModalLexer {

    /** Lexer-Modus, in dem ein Token entstanden ist. */
    public enum Mode {
        /** vJava-Code. */
        CODE,
        /** Text eines Strings. */
        STRING,
        /** Ausdruck in {@code [ … ]} innerhalb eines Strings. */
        INTERPOLATION,
        /** Inline-Tag {@code { … }} innerhalb eines Strings. */
        MARKUP,
        /** Eingebetteter Java-Block. */
        JAVA,
        /** In Java eingebetteter GLSL-Text. */
        GLSL
    }

    /** Tokenart. */
    public enum Kind {
        /** Leerzeichen und Tabulatoren. */
        WHITESPACE,
        /** Zeilenumbruch (CODE). */
        NEWLINE,
        /** Zeilenkommentar {@code #} oder {@code //}. */
        COMMENT,
        /** Bezeichner oder Schlüsselwort. */
        WORD,
        /** Zahl. */
        NUMBER,
        /** Operator oder Interpunktion. */
        OPERATOR,
        /** Öffnendes Anführungszeichen. */
        STRING_OPEN,
        /** Text im String. */
        STRING_TEXT,
        /** Escape-Sequenz (<code>\n</code>, <code>[[</code>, <code>{{</code>). */
        STRING_ESCAPE,
        /** Schließendes Anführungszeichen. */
        STRING_CLOSE,
        /** {@code [} der Interpolation. */
        INTERPOLATION_OPEN,
        /** {@code ]} der Interpolation. */
        INTERPOLATION_CLOSE,
        /** <code>{</code> des Tags. */
        MARKUP_OPEN,
        /** Tag-Name ohne führenden Schrägstrich. */
        MARKUP_NAME,
        /** Argumenttext eines Tags. */
        MARKUP_VALUE,
        /** <code>}</code> des Tags. */
        MARKUP_CLOSE,
        /** <code>@-&gt;{</code>. */
        JAVA_OPEN,
        /** Java-Quelltext. */
        JAVA_TEXT,
        /** <code>}&lt;&lt;</code>. */
        JAVA_CLOSE,
        /** Öffnendes Anführungszeichen (bzw. Textblock) eines GLSL-Strings. */
        GLSL_OPEN,
        /** GLSL-Quelltext. */
        GLSL_TEXT,
        /** Schließendes Anführungszeichen (bzw. Textblock) eines GLSL-Strings. */
        GLSL_CLOSE
    }

    /**
     * Token.
     *
     * @param kind  Tokenart
     * @param mode  Modus, in dem das Token entstand
     * @param start Beginn (inklusive, UTF-16-Offset)
     * @param end   Ende (exklusive)
     * @param depth Anzahl aktiver Modi (CODE allein = 1)
     * @param text  Quelltext des Tokens
     */
    public record Token(Kind kind, Mode mode, int start, int end, int depth, String text) {
    }

    /**
     * Lexer-Fehler mit Position.
     *
     * @param offset  Versatz im Quelltext
     * @param line    Zeile (1-basiert)
     * @param column  Spalte (1-basiert)
     * @param message Meldung
     */
    public record LexError(int offset, int line, int column, String message) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param tokens verlustfreie Tokenfolge
     * @param errors Fehler in Quelltextreihenfolge
     */
    public record Result(List<Token> tokens, List<LexError> errors) {

        /** Kopiert die Listen unveränderlich. */
        public Result {
            tokens = List.copyOf(tokens);
            errors = List.copyOf(errors);
        }

        /**
         * Größte Modus-Tiefe aller Tokens.
         *
         * @return Tiefe (mindestens 1 bei nicht leerer Eingabe)
         */
        public int maxDepth() {
            int max = 0;
            for (Token t : tokens) {
                max = Math.max(max, t.depth());
            }
            return max;
        }

        /**
         * Setzt die Tokentexte wieder zusammen.
         *
         * @return Quelltext
         */
        public String join() {
            StringBuilder sb = new StringBuilder();
            for (Token t : tokens) {
                sb.append(t.text());
            }
            return sb.toString();
        }
    }

    /** Modus-Rahmen für STRING, INTERPOLATION und MARKUP. */
    private static final class Frame {
        private final Mode mode;
        private final char quote;
        private int brackets;
        private boolean afterOpen = true;

        private Frame(Mode mode, char quote) {
            this.mode = mode;
            this.quote = quote;
        }
    }

    private static final List<String> TWO_CHAR_OPERATORS =
            List.of("==", "!=", "<=", ">=", "&&", "||", "->", "=>", "::");

    private final String src;
    private final List<Token> tokens = new ArrayList<>();
    private final List<LexError> errors = new ArrayList<>();
    private final Deque<Frame> stack = new ArrayDeque<>();
    private int pos;
    private boolean glslEmitted;

    private ModalLexer(String src) {
        this.src = src;
    }

    /**
     * Zerlegt Quelltext in Tokens.
     *
     * @param source vJava-Quelltext
     * @return Tokens und Fehler
     */
    public static Result lex(String source) {
        Objects.requireNonNull(source, "source");
        ModalLexer lexer = new ModalLexer(source);
        lexer.run();
        return new Result(lexer.tokens, lexer.errors);
    }

    private void run() {
        while (pos < src.length()) {
            Frame top = stack.peek();
            if (top == null) {
                lexCode();
            } else {
                switch (top.mode) {
                    case STRING -> lexString(top);
                    case INTERPOLATION -> lexInterpolation(top);
                    default -> lexMarkup(top);
                }
            }
        }
        if (!stack.isEmpty()) {
            error(src.length(), "Unerwartetes Ende der Eingabe im Modus " + stack.peek().mode);
        }
    }

    private int depth() {
        return stack.size() + 1;
    }

    private void emit(Kind kind, Mode mode, int start, int end) {
        tokens.add(new Token(kind, mode, start, end, depth(), src.substring(start, end)));
        pos = end;
    }

    private void error(int offset, String message) {
        int line = 1;
        int lineStart = 0;
        for (int i = 0; i < offset && i < src.length(); i++) {
            if (src.charAt(i) == '\n') {
                line++;
                lineStart = i + 1;
            }
        }
        errors.add(new LexError(offset, line, offset - lineStart + 1, message));
    }

    /** Bricht alle offenen String-, Interpolations- und Tag-Modi ab (Zeilenende ohne Abschluss). */
    private void unwind(String message) {
        error(pos, message);
        stack.clear();
    }

    private boolean atNewline() {
        char c = src.charAt(pos);
        return c == '\n' || c == '\r';
    }

    // ---------------------------------------------------------------------------------------------------------------
    // CODE
    // ---------------------------------------------------------------------------------------------------------------

    private void lexCode() {
        lexExpressionToken(Mode.CODE, true);
    }

    /** Gemeinsame Token-Regeln von CODE und INTERPOLATION; Strings öffnen den Modus STRING. */
    private void lexExpressionToken(Mode mode, boolean code) {
        char c = src.charAt(pos);
        if (c == '\n' || c == '\r') {
            int end = c == '\r' && pos + 1 < src.length() && src.charAt(pos + 1) == '\n' ? pos + 2 : pos + 1;
            emit(Kind.NEWLINE, mode, pos, end);
        } else if (c == ' ' || c == '\t') {
            emit(Kind.WHITESPACE, mode, pos, scanWhile(pos, ch -> ch == ' ' || ch == '\t'));
        } else if (code && (c == '#' || src.startsWith("//", pos))) {
            emit(Kind.COMMENT, mode, pos, scanWhile(pos, ch -> ch != '\n' && ch != '\r'));
        } else if (code && src.startsWith("@->{", pos)) {
            lexJavaBlock();
        } else if (c == '"' || c == '\'') {
            emit(Kind.STRING_OPEN, mode, pos, pos + 1);
            stack.push(new Frame(Mode.STRING, c));
        } else if (c >= '0' && c <= '9') {
            emit(Kind.NUMBER, mode, pos, scanNumber(pos));
        } else if (Character.isLetter(c) || c == '_') {
            emit(Kind.WORD, mode, pos, scanWhile(pos, ch -> Character.isLetterOrDigit(ch) || ch == '_'));
        } else {
            for (String op : TWO_CHAR_OPERATORS) {
                if (src.startsWith(op, pos)) {
                    emit(Kind.OPERATOR, mode, pos, pos + 2);
                    return;
                }
            }
            emit(Kind.OPERATOR, mode, pos, pos + Character.charCount(src.codePointAt(pos)));
        }
    }

    private int scanWhile(int from, java.util.function.IntPredicate predicate) {
        int i = from;
        while (i < src.length() && predicate.test(src.charAt(i))) {
            i++;
        }
        return i;
    }

    private int scanNumber(int from) {
        int i = scanWhile(from, ch -> (ch >= '0' && ch <= '9') || ch == '_');
        if (i + 1 < src.length() && src.charAt(i) == '.' && Character.isDigit(src.charAt(i + 1))) {
            i = scanWhile(i + 1, Character::isDigit);
        }
        if (i < src.length() && (src.charAt(i) == 'e' || src.charAt(i) == 'E')) {
            int j = i + 1;
            if (j < src.length() && (src.charAt(j) == '+' || src.charAt(j) == '-')) {
                j++;
            }
            if (j < src.length() && Character.isDigit(src.charAt(j))) {
                i = scanWhile(j, Character::isDigit);
            }
        }
        return i;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // STRING, INTERPOLATION, MARKUP
    // ---------------------------------------------------------------------------------------------------------------

    private void lexString(Frame frame) {
        char c = src.charAt(pos);
        if (atNewline()) {
            unwind("String nicht geschlossen");
        } else if (c == frame.quote) {
            emit(Kind.STRING_CLOSE, Mode.STRING, pos, pos + 1);
            stack.pop();
        } else if (c == '\\') {
            int end = pos + 1 < src.length() && !(src.charAt(pos + 1) == '\n' || src.charAt(pos + 1) == '\r')
                    ? pos + 1 + Character.charCount(src.codePointAt(pos + 1)) : pos + 1;
            emit(Kind.STRING_ESCAPE, Mode.STRING, pos, end);
        } else if (src.startsWith("[[", pos) || src.startsWith("{{", pos)) {
            emit(Kind.STRING_ESCAPE, Mode.STRING, pos, pos + 2);
        } else if (c == '[') {
            emit(Kind.INTERPOLATION_OPEN, Mode.STRING, pos, pos + 1);
            stack.push(new Frame(Mode.INTERPOLATION, '\0'));
        } else if (c == '{') {
            emit(Kind.MARKUP_OPEN, Mode.STRING, pos, pos + 1);
            stack.push(new Frame(Mode.MARKUP, '\0'));
        } else {
            char quote = frame.quote;
            emit(Kind.STRING_TEXT, Mode.STRING, pos, scanWhile(pos,
                    ch -> ch != quote && ch != '\\' && ch != '[' && ch != '{' && ch != '\n' && ch != '\r'));
        }
    }

    private void lexInterpolation(Frame frame) {
        char c = src.charAt(pos);
        if (atNewline()) {
            unwind("Interpolation nicht geschlossen");
        } else if (c == ']') {
            if (frame.brackets > 0) {
                frame.brackets--;
                emit(Kind.OPERATOR, Mode.INTERPOLATION, pos, pos + 1);
            } else {
                emit(Kind.INTERPOLATION_CLOSE, Mode.INTERPOLATION, pos, pos + 1);
                stack.pop();
            }
        } else if (c == '[') {
            frame.brackets++;
            emit(Kind.OPERATOR, Mode.INTERPOLATION, pos, pos + 1);
        } else {
            lexExpressionToken(Mode.INTERPOLATION, false);
        }
    }

    private void lexMarkup(Frame frame) {
        char c = src.charAt(pos);
        if (atNewline()) {
            unwind("Tag nicht geschlossen");
        } else if (c == '}') {
            emit(Kind.MARKUP_CLOSE, Mode.MARKUP, pos, pos + 1);
            stack.pop();
        } else if (c == '[') {
            emit(Kind.INTERPOLATION_OPEN, Mode.MARKUP, pos, pos + 1);
            stack.push(new Frame(Mode.INTERPOLATION, '\0'));
        } else if (frame.afterOpen && c == '/') {
            emit(Kind.OPERATOR, Mode.MARKUP, pos, pos + 1);
        } else if (frame.afterOpen && (Character.isLetter(c) || c == '_')) {
            frame.afterOpen = false;
            emit(Kind.MARKUP_NAME, Mode.MARKUP, pos, scanWhile(pos, ch -> Character.isLetterOrDigit(ch) || ch == '_'));
        } else if (c == '=') {
            frame.afterOpen = false;
            emit(Kind.OPERATOR, Mode.MARKUP, pos, pos + 1);
        } else {
            frame.afterOpen = false;
            emit(Kind.MARKUP_VALUE, Mode.MARKUP, pos, scanWhile(pos, ch -> ch != '}' && ch != '[' && ch != '\n'
                    && ch != '\r'));
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // JAVA und GLSL
    // ---------------------------------------------------------------------------------------------------------------

    private void lexJavaBlock() {
        int open = pos;
        emit(Kind.JAVA_OPEN, Mode.JAVA, open, open + 4);
        stack.push(new Frame(Mode.JAVA, '\0'));
        int textStart = pos;
        int markerEnd = -1;
        int i = pos;
        int len = src.length();
        while (i < len) {
            if (src.startsWith("}<<", i)) {
                flushJava(textStart, i);
                stack.pop();
                emit(Kind.JAVA_CLOSE, Mode.JAVA, i, i + 3);
                return;
            }
            char c = src.charAt(i);
            if (src.startsWith("//", i)) {
                i = scanWhile(i, ch -> ch != '\n');
            } else if (src.startsWith("/*", i)) {
                int close = src.indexOf("*/", i + 2);
                int end = close < 0 ? len : close + 2;
                if (close >= 0 && src.substring(i + 2, close).trim().toLowerCase(Locale.ROOT).equals("glsl")) {
                    markerEnd = end;
                }
                i = end;
            } else if (src.startsWith("\"\"\"", i)) {
                i = javaQuoted(i, 3, textStart, markerEnd);
                textStart = glslEmitted ? i : textStart;
                glslEmitted = false;
            } else if (c == '"') {
                i = javaQuoted(i, 1, textStart, markerEnd);
                textStart = glslEmitted ? i : textStart;
                glslEmitted = false;
            } else if (c == '\'') {
                i++;
                while (i < len && src.charAt(i) != '\'' && src.charAt(i) != '\n') {
                    i += src.charAt(i) == '\\' ? 2 : 1;
                }
                i = Math.min(len, i + 1);
            } else {
                i++;
            }
        }
        flushJava(textStart, len);
        stack.pop();
        error(open, "Java-Block nicht mit }<< geschlossen");
    }

    /**
     * Verarbeitet ein Java-Literal ab {@code i}; GLSL-Literale werden in eigene Tokens zerlegt.
     *
     * @return Position hinter dem Literal; {@code glslEmitted} zeigt, ob es in GLSL-Tokens zerlegt wurde
     */
    private int javaQuoted(int i, int quoteLen, int textStart, int markerEnd) {
        int len = src.length();
        boolean textBlock = quoteLen == 3;
        int contentStart = i + quoteLen;
        int j = contentStart;
        int close = -1;
        while (j < len) {
            if (src.charAt(j) == '\\') {
                j += 2;
                continue;
            }
            if (textBlock ? src.startsWith("\"\"\"", j) : src.charAt(j) == '"') {
                close = j;
                break;
            }
            if (!textBlock && src.charAt(j) == '\n') {
                break;
            }
            j++;
        }
        int end = close < 0 ? Math.min(j, len) : close + quoteLen;
        boolean marked = markerEnd >= 0 && src.substring(markerEnd, i).isBlank();
        String content = src.substring(contentStart, close < 0 ? end : close);
        boolean glsl = marked || content.stripLeading().startsWith("#version");
        if (!glsl || close < 0) {
            return end;
        }
        flushJava(textStart, i);
        emit(Kind.GLSL_OPEN, Mode.GLSL, i, contentStart);
        if (close > contentStart) {
            stack.push(new Frame(Mode.GLSL, '\0'));
            emit(Kind.GLSL_TEXT, Mode.GLSL, contentStart, close);
            stack.pop();
        }
        emit(Kind.GLSL_CLOSE, Mode.GLSL, close, close + quoteLen);
        glslEmitted = true;
        return end;
    }

    private void flushJava(int from, int to) {
        if (to > from) {
            tokens.add(new Token(Kind.JAVA_TEXT, Mode.JAVA, from, to, depth(), src.substring(from, to)));
        }
        pos = to;
    }
}
