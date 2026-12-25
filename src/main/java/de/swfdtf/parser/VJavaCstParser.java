package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static de.swfdtf.parser.VJavaSyntaxKind.AMP2;
import static de.swfdtf.parser.VJavaSyntaxKind.ARG;
import static de.swfdtf.parser.VJavaSyntaxKind.ARG_LIST;
import static de.swfdtf.parser.VJavaSyntaxKind.ASSIGN_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.ASYNC_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.AS_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.AWAIT_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.BANG;
import static de.swfdtf.parser.VJavaSyntaxKind.BIN_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.BLOCK;
import static de.swfdtf.parser.VJavaSyntaxKind.CALL_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.CALL_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.CALL_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.CHOICE_ACTION;
import static de.swfdtf.parser.VJavaSyntaxKind.COLON;
import static de.swfdtf.parser.VJavaSyntaxKind.COLON2;
import static de.swfdtf.parser.VJavaSyntaxKind.COMMA;
import static de.swfdtf.parser.VJavaSyntaxKind.COMMAND_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.COMMENT;
import static de.swfdtf.parser.VJavaSyntaxKind.DEFAULT_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.DEFINE_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.DEFINE_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.DEF_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.DOLLAR;
import static de.swfdtf.parser.VJavaSyntaxKind.DOT;
import static de.swfdtf.parser.VJavaSyntaxKind.ELIF_CLAUSE;
import static de.swfdtf.parser.VJavaSyntaxKind.ELIF_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.ELSE_CLAUSE;
import static de.swfdtf.parser.VJavaSyntaxKind.ELSE_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.ENUM_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.ENUM_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.ENUM_VARIANT;
import static de.swfdtf.parser.VJavaSyntaxKind.EQ;
import static de.swfdtf.parser.VJavaSyntaxKind.EQ2;
import static de.swfdtf.parser.VJavaSyntaxKind.ERROR;
import static de.swfdtf.parser.VJavaSyntaxKind.ERROR_TOKEN;
import static de.swfdtf.parser.VJavaSyntaxKind.EXPORT_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.EXPORT_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.FALSE_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.FAT_ARROW;
import static de.swfdtf.parser.VJavaSyntaxKind.FIELD_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.FLOAT_NUMBER;
import static de.swfdtf.parser.VJavaSyntaxKind.FN_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.FN_TYPE;
import static de.swfdtf.parser.VJavaSyntaxKind.FROM_IMPORT_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.FROM_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.GT;
import static de.swfdtf.parser.VJavaSyntaxKind.GTEQ;
import static de.swfdtf.parser.VJavaSyntaxKind.IDENT;
import static de.swfdtf.parser.VJavaSyntaxKind.IF_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.IF_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.IF_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.IMPORT_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.IMPORT_ITEM;
import static de.swfdtf.parser.VJavaSyntaxKind.IMPORT_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.INDEX_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.INT_NUMBER;
import static de.swfdtf.parser.VJavaSyntaxKind.JAVA_BLOCK;
import static de.swfdtf.parser.VJavaSyntaxKind.JAVA_BLOCK_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.JAVA_DESCRIPTION;
import static de.swfdtf.parser.VJavaSyntaxKind.JUMP_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.JUMP_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.KEYWORD;
import static de.swfdtf.parser.VJavaSyntaxKind.JAVA_IMPORT_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.LABEL_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.LABEL_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.LAMBDA_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.LET_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.LET_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.LIST_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.LITERAL;
import static de.swfdtf.parser.VJavaSyntaxKind.LT;
import static de.swfdtf.parser.VJavaSyntaxKind.LTEQ;
import static de.swfdtf.parser.VJavaSyntaxKind.L_BRACK;
import static de.swfdtf.parser.VJavaSyntaxKind.L_PAREN;
import static de.swfdtf.parser.VJavaSyntaxKind.MATCH_ARM;
import static de.swfdtf.parser.VJavaSyntaxKind.MATCH_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.MATCH_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.MENU_CONDITION;
import static de.swfdtf.parser.VJavaSyntaxKind.MENU_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.MENU_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.MINUS;
import static de.swfdtf.parser.VJavaSyntaxKind.MODULE_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.MODULE_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.NAME;
import static de.swfdtf.parser.VJavaSyntaxKind.NAME_REF;
import static de.swfdtf.parser.VJavaSyntaxKind.NEQ;
import static de.swfdtf.parser.VJavaSyntaxKind.NEWLINE;
import static de.swfdtf.parser.VJavaSyntaxKind.NOT_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.PARAM;
import static de.swfdtf.parser.VJavaSyntaxKind.PARAM_LIST;
import static de.swfdtf.parser.VJavaSyntaxKind.PAREN_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.PATH;
import static de.swfdtf.parser.VJavaSyntaxKind.PATH_TYPE;
import static de.swfdtf.parser.VJavaSyntaxKind.PERCENT;
import static de.swfdtf.parser.VJavaSyntaxKind.PIPE2;
import static de.swfdtf.parser.VJavaSyntaxKind.PLUS;
import static de.swfdtf.parser.VJavaSyntaxKind.PREFIX_EXPR;
import static de.swfdtf.parser.VJavaSyntaxKind.PUB_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.RECORD_DECL;
import static de.swfdtf.parser.VJavaSyntaxKind.RECORD_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.RETURN_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.RETURN_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.RET_TYPE;
import static de.swfdtf.parser.VJavaSyntaxKind.R_BRACK;
import static de.swfdtf.parser.VJavaSyntaxKind.R_PAREN;
import static de.swfdtf.parser.VJavaSyntaxKind.SAY_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.SEALED_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.SLASH;
import static de.swfdtf.parser.VJavaSyntaxKind.SOURCE_FILE;
import static de.swfdtf.parser.VJavaSyntaxKind.STAR;
import static de.swfdtf.parser.VJavaSyntaxKind.STRING;
import static de.swfdtf.parser.VJavaSyntaxKind.STRUCT_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.THEN_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.THIN_ARROW;
import static de.swfdtf.parser.VJavaSyntaxKind.TRUE_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.TYPE_ANNOTATION;
import static de.swfdtf.parser.VJavaSyntaxKind.TYPE_ARG_LIST;
import static de.swfdtf.parser.VJavaSyntaxKind.TYPE_PARAM_LIST;
import static de.swfdtf.parser.VJavaSyntaxKind.VAR_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.WHILE_KW;
import static de.swfdtf.parser.VJavaSyntaxKind.WHILE_STMT;
import static de.swfdtf.parser.VJavaSyntaxKind.WHITESPACE;

/**
 * Fehlertoleranter, verlustfreier vJava-Parser mit Concrete-Syntax-Tree ({@code #5223}) und inkrementellem
 * Reparsing über den Red-Green-Tree ({@code #5224}).
 *
 * <p><b>Lexer:</b> Jedes Zeichen landet in genau einem Token; Whitespace, Zeilenumbrüche und Kommentare
 * ({@code #}, {@code //}) bleiben als Trivia erhalten. Nicht geschlossene Strings und Java-Blöcke sowie unbekannte
 * Zeichen werden zu {@link VJavaSyntaxKind#ERROR_TOKEN}. Java-Blöcke {@code @->{ … }<<} sind ein einziges Token
 * (Strings, Zeichen- und Textblöcke sowie Kommentare der eingebetteten Java-Quelle werden übersprungen).</p>
 *
 * <p><b>Parser:</b> zeilen- und einrückungsbasiert wie die bestehende vJava-Pipeline; eine Anweisung umfasst ihre
 * Kopfzeile und alle stärker eingerückten Folgezeilen ({@link VJavaSyntaxKind#BLOCK}). Ausdrücke parst ein
 * Pratt-Parser. Unerwartete Token werden in {@link VJavaSyntaxKind#ERROR}-Knoten eingepackt, fehlende Elemente als
 * leere {@code ERROR}-Knoten markiert — der Parser bricht nie ab, und {@code print(parse(src)) == src} gilt für
 * jede Eingabe. Knotenarten und Fassaden stammen aus {@code vjava.ungram} ({@link VJavaGrammarCodegen}).</p>
 *
 * <p><b>Inkrementell:</b> {@link #reparse(VJavaSyntaxTree, VJavaSyntaxTree.Edit)} lext und parst nur den Bereich
 * zwischen dem letzten Top-Level-Anker vor und dem ersten Anker hinter der Änderung neu (Anker = Top-Level-Knoten in
 * Spalte 0, der nicht mit {@code elif}/{@code else} beginnt) und übernimmt alle übrigen Wurzelkinder unverändert
 * (strukturelles Sharing). Kann der Bereich die Umgebung beeinflussen (z. B. neu geöffneter Java-Block), wird
 * vollständig neu geparst.</p>
 */
public final class VJavaCstParser {

    private static final String JAVA_OPEN = "@->{";
    private static final String JAVA_CLOSE = "}<<";
    private static final int PREFIX_BP = 8;

    private VJavaCstParser() {
    }

    /**
     * Parst einen Quelltext mit frischem Cache.
     *
     * @param text Quelltext
     * @return verlustfreier Baum
     */
    public static VJavaSyntaxTree parse(String text) {
        return parse(text, new GreenNodeCache());
    }

    /**
     * Parst einen Quelltext.
     *
     * @param text  Quelltext
     * @param cache Internierungs-Cache des Dokuments
     * @return verlustfreier Baum
     */
    public static VJavaSyntaxTree parse(String text, GreenNodeCache cache) {
        List<GreenToken> tokens = lex(text, 0, text.length(), cache);
        GreenNode root = new GreenNode(SOURCE_FILE, new Parser(tokens, cache).parseRoot());
        return new VJavaSyntaxTree(text, root, cache, new VJavaSyntaxTree.Reparse(false, 0, text.length(), 0));
    }

    /**
     * Rekonstruiert den Quelltext eines Green-Elements.
     *
     * @param element Element
     * @return Quelltext
     */
    public static String print(GreenElement element) {
        StringBuilder sb = new StringBuilder(element.width());
        element.appendText(sb);
        return sb.toString();
    }

    /**
     * Zerlegt einen Quelltext verlustfrei in Token.
     *
     * @param text Quelltext
     * @return Token (Konkatenation ergibt {@code text})
     */
    public static List<GreenToken> tokenize(String text) {
        return lex(text, 0, text.length(), new GreenNodeCache());
    }

    /**
     * Wendet eine Änderung an und parst nur den betroffenen Top-Level-Bereich neu.
     *
     * @param old  Vorgängerbaum
     * @param edit Änderung
     * @return neuer Baum, der unveränderte Teilbäume mit {@code old} teilt
     * @throws IllegalArgumentException wenn die Änderung außerhalb des Texts liegt
     */
    public static VJavaSyntaxTree reparse(VJavaSyntaxTree old, VJavaSyntaxTree.Edit edit) {
        String oldText = old.text();
        String newText = edit.apply(oldText);
        GreenNodeCache cache = old.cache();
        GreenNode root = old.green();
        int n = root.childCount();
        int editStart = edit.offset();
        int editEnd = edit.offset() + edit.deletedLength();
        int delta = edit.insertedText().length() - edit.deletedLength();

        int first = 0;
        int fragStart = 0;
        int last = n;
        int fragEndOld = oldText.length();
        int off = 0;
        for (int i = 0; i < n; i++) {
            GreenElement c = root.child(i);
            if (isAnchor(c, off, oldText)) {
                if (off < editStart) {
                    first = i;
                    fragStart = off;
                } else if (off > editEnd) {
                    last = i;
                    fragEndOld = off;
                    break;
                }
            }
            off += c.width();
        }
        int fragEndNew = fragEndOld + delta;
        List<GreenToken> tokens = lex(newText, fragStart, fragEndNew, cache);
        if (fragEndNew < newText.length() && !tokens.isEmpty()) {
            GreenToken lastTok = tokens.get(tokens.size() - 1);
            if (lastTok.kind() == ERROR_TOKEN && lastTok.text().startsWith(JAVA_OPEN)) {
                return parse(newText, cache);
            }
        }
        if (fragStart > 0) {
            for (GreenToken t : tokens) {
                if (!t.kind().isTrivia()) {
                    if (t.kind() == ELIF_KW || t.kind() == ELSE_KW) {
                        return parse(newText, cache);
                    }
                    break;
                }
            }
        }
        List<GreenElement> fragment = new Parser(tokens, cache).parseRoot();
        List<GreenElement> children = new ArrayList<>(first + fragment.size() + (n - last));
        for (int i = 0; i < first; i++) {
            children.add(root.child(i));
        }
        children.addAll(fragment);
        for (int i = last; i < n; i++) {
            children.add(root.child(i));
        }
        return new VJavaSyntaxTree(newText, new GreenNode(SOURCE_FILE, children), cache,
                new VJavaSyntaxTree.Reparse(true, fragStart, fragEndNew - fragStart, first + (n - last)));
    }

    private static boolean isAnchor(GreenElement element, int offset, String text) {
        if (!(element instanceof GreenNode node)) {
            return false;
        }
        if (offset > 0) {
            char before = text.charAt(offset - 1);
            if (before != '\n' && before != '\r') {
                return false;
            }
        }
        GreenToken t = node.firstToken();
        return t != null && !t.kind().isTrivia() && t.kind() != ELIF_KW && t.kind() != ELSE_KW;
    }

    // =================================================================================================================
    // Lexer
    // =================================================================================================================

    private static List<GreenToken> lex(String s, int from, int to, GreenNodeCache cache) {
        List<GreenToken> out = new ArrayList<>();
        int i = from;
        while (i < to) {
            char c = s.charAt(i);
            int j;
            VJavaSyntaxKind kind;
            if (c == '\n') {
                j = i + 1;
                kind = NEWLINE;
            } else if (c == '\r') {
                j = i + 1 < to && s.charAt(i + 1) == '\n' ? i + 2 : i + 1;
                kind = NEWLINE;
            } else if (isHorizontalSpace(c)) {
                j = i + 1;
                while (j < to && isHorizontalSpace(s.charAt(j))) {
                    j++;
                }
                kind = WHITESPACE;
            } else if (c == '#' && hexColorEnd(s, i, to, out) > 0) {
                // Hex-Farbliteral (#RRGGBB) als Argument, kein Kommentar
                j = hexColorEnd(s, i, to, out);
                kind = INT_NUMBER;
            } else if (c == '#' || (c == '/' && i + 1 < to && s.charAt(i + 1) == '/')) {
                j = lineEnd(s, i, to);
                kind = COMMENT;
            } else if (c == '"' || c == '\'') {
                int end = scanString(s, i, to);
                j = end >= 0 ? end : -end - 1;
                kind = end >= 0 ? STRING : ERROR_TOKEN;
            } else if (i + JAVA_OPEN.length() <= to && s.startsWith(JAVA_OPEN, i)) {
                int end = scanJavaBlock(s, i + JAVA_OPEN.length(), to);
                j = end < 0 ? to : end;
                kind = end < 0 ? ERROR_TOKEN : JAVA_BLOCK;
            } else if (c >= '0' && c <= '9') {
                j = i + 1;
                while (j < to && (isDigit(s.charAt(j)) || s.charAt(j) == '_')) {
                    j++;
                }
                kind = INT_NUMBER;
                if (j + 1 < to && s.charAt(j) == '.' && isDigit(s.charAt(j + 1))) {
                    j += 2;
                    while (j < to && isDigit(s.charAt(j))) {
                        j++;
                    }
                    kind = FLOAT_NUMBER;
                }
                if (j < to && (s.charAt(j) == 'e' || s.charAt(j) == 'E')) {
                    int k = j + 1;
                    if (k < to && (s.charAt(k) == '+' || s.charAt(k) == '-')) {
                        k++;
                    }
                    if (k < to && isDigit(s.charAt(k))) {
                        while (k < to && isDigit(s.charAt(k))) {
                            k++;
                        }
                        j = k;
                        kind = FLOAT_NUMBER;
                    }
                }
            } else if (Character.isLetter(s.codePointAt(i)) || c == '_') {
                j = i + Character.charCount(s.codePointAt(i));
                while (j < to) {
                    int cp = s.codePointAt(j);
                    if (!Character.isLetterOrDigit(cp) && cp != '_') {
                        break;
                    }
                    j += Character.charCount(cp);
                }
                if (j > to) {
                    j = to;
                }
                VJavaSyntaxKind kw = VJavaSyntaxKind.keyword(s.substring(i, j));
                kind = kw != null ? kw : IDENT;
            } else {
                kind = null;
                j = i;
                for (VJavaSyntaxKind p : VJavaSyntaxKind.PUNCTUATION) {
                    String pt = p.text();
                    if (i + pt.length() <= to && s.startsWith(pt, i)) {
                        kind = p;
                        j = i + pt.length();
                        break;
                    }
                }
                if (kind == null) {
                    kind = ERROR_TOKEN;
                    j = Math.min(to, i + Character.charCount(s.codePointAt(i)));
                }
            }
            out.add(cache.token(kind, s.substring(i, j)));
            i = j;
        }
        return out;
    }

    private static boolean isHorizontalSpace(char c) {
        return c == ' ' || c == '\t' || c == '\f' || c == '\u000B';
    }

    /**
     * Liefert das Ende eines Hex-Farbliterals ({@code #RGB}, {@code #RGBA}, {@code #RRGGBB}, {@code #RRGGBBAA})
     * ab {@code i} oder {@code -1}. Nur nach {@code (}, {@code ,} oder {@code =}, sonst ist {@code #} ein Kommentar.
     */
    private static int hexColorEnd(String s, int i, int to, List<GreenToken> out) {
        int p = out.size() - 1;
        while (p >= 0 && out.get(p).kind() == WHITESPACE) {
            p--;
        }
        if (p < 0 || (out.get(p).kind() != L_PAREN && out.get(p).kind() != COMMA && out.get(p).kind() != EQ)) {
            return -1;
        }
        int j = i + 1;
        while (j < to && Character.digit(s.charAt(j), 16) >= 0 && s.charAt(j) < 128) {
            j++;
        }
        int n = j - i - 1;
        boolean boundary = j >= to || !(Character.isLetterOrDigit(s.charAt(j)) || s.charAt(j) == '_');
        return boundary && (n == 3 || n == 4 || n == 6 || n == 8) ? j : -1;
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static int lineEnd(String s, int i, int to) {
        int j = i;
        while (j < to && s.charAt(j) != '\n' && s.charAt(j) != '\r') {
            j++;
        }
        return j;
    }

    /**
     * Liefert das Ende eines geschlossenen Strings (hinter dem Quote) oder {@code -(Zeilenende) - 1} bei offenem
     * String.
     */
    private static int scanString(String s, int i, int to) {
        char quote = s.charAt(i);
        int j = i + 1;
        while (j < to) {
            char ch = s.charAt(j);
            if (ch == '\n' || ch == '\r') {
                return -j - 1;
            }
            if (ch == '\\' && j + 1 < to && s.charAt(j + 1) != '\n' && s.charAt(j + 1) != '\r') {
                j += 2;
                continue;
            }
            j++;
            if (ch == quote) {
                return j;
            }
        }
        return -Math.min(j, to) - 1;
    }

    /** Sucht {@code }<<} außerhalb von Java-Strings/-Kommentaren; liefert Ende oder {@code -1}. */
    private static int scanJavaBlock(String s, int from, int to) {
        int j = from;
        while (j < to) {
            char ch = s.charAt(j);
            if (ch == '}' && j + JAVA_CLOSE.length() <= to && s.startsWith(JAVA_CLOSE, j)) {
                return j + JAVA_CLOSE.length();
            }
            if (ch == '/' && j + 1 < to && s.charAt(j + 1) == '/') {
                j = lineEnd(s, j, to);
            } else if (ch == '/' && j + 1 < to && s.charAt(j + 1) == '*') {
                int close = s.indexOf("*/", j + 2);
                j = close < 0 || close + 2 > to ? to : close + 2;
            } else if (ch == '"' && j + 2 < to && s.charAt(j + 1) == '"' && s.charAt(j + 2) == '"') {
                j += 3;
                while (j < to && !(s.startsWith("\"\"\"", j) && j + 3 <= to)) {
                    j += s.charAt(j) == '\\' ? 2 : 1;
                }
                j = Math.min(to, j + 3);
            } else if (ch == '"' || ch == '\'') {
                j++;
                while (j < to && s.charAt(j) != ch && s.charAt(j) != '\n') {
                    j += s.charAt(j) == '\\' ? 2 : 1;
                }
                j = Math.min(to, j + 1);
            } else {
                j++;
            }
        }
        return -1;
    }

    // =================================================================================================================
    // Parser
    // =================================================================================================================

    private enum Ctx {
        ROOT,
        BLOCK,
        MATCH,
        ENUM
    }

    private record Line(int start, int end, int contentEnd, int indent, boolean blank) {
    }

    private record Header(VJavaSyntaxKind kind, boolean acceptsBlock) {
    }

    private static final class Parser {
        private final List<GreenToken> tokens;
        private final GreenNodeCache cache;
        private final List<Line> lines = new ArrayList<>();
        private final List<GreenElement> stack = new ArrayList<>();
        private final Deque<int[]> frames = new ArrayDeque<>();
        private int pos;
        private int limit;
        private boolean sawMatch;

        Parser(List<GreenToken> tokens, GreenNodeCache cache) {
            this.tokens = tokens;
            this.cache = cache;
            int i = 0;
            while (i < tokens.size()) {
                int start = i;
                while (i < tokens.size() && tokens.get(i).kind() != NEWLINE) {
                    i++;
                }
                int contentEnd = i;
                if (i < tokens.size()) {
                    i++;
                }
                int indent = 0;
                if (tokens.get(start).kind() == WHITESPACE && start < contentEnd) {
                    for (char ch : tokens.get(start).text().toCharArray()) {
                        indent = ch == '\t' ? (indent / 4 + 1) * 4 : indent + 1;
                    }
                }
                boolean blank = true;
                for (int k = start; k < contentEnd; k++) {
                    if (!tokens.get(k).kind().isTrivia()) {
                        blank = false;
                        break;
                    }
                }
                lines.add(new Line(start, i, contentEnd, indent, blank));
            }
        }

        List<GreenElement> parseRoot() {
            parseLines(0, lines.size(), Ctx.ROOT);
            return stack;
        }

        // ---- Baumaufbau ----

        private void start(VJavaSyntaxKind kind) {
            flushTrivia();
            frames.push(new int[]{kind.ordinal(), stack.size()});
        }

        private int checkpoint() {
            return stack.size();
        }

        private void startAt(int cp, VJavaSyntaxKind kind) {
            frames.push(new int[]{kind.ordinal(), cp});
        }

        private void finish() {
            int[] f = frames.pop();
            List<GreenElement> sub = stack.subList(f[1], stack.size());
            GreenNode node = cache.node(VJavaSyntaxKind.values()[f[0]], new ArrayList<>(sub));
            sub.clear();
            stack.add(node);
        }

        private void missing() {
            start(ERROR);
            finish();
        }

        // ---- Zeilencursor ----

        private void enterLine(Line l) {
            pos = l.start();
            limit = l.contentEnd();
        }

        private VJavaSyntaxKind peek() {
            return peekNth(0);
        }

        private VJavaSyntaxKind peekNth(int n) {
            int seen = 0;
            for (int i = pos; i < limit; i++) {
                VJavaSyntaxKind k = tokens.get(i).kind();
                if (!k.isTrivia()) {
                    if (seen == n) {
                        return k;
                    }
                    seen++;
                }
            }
            return null;
        }

        private boolean javaImport() {
            int seen = 0;
            for (int i = pos; i < limit; i++) {
                if (!tokens.get(i).kind().isTrivia() && seen++ == 1) {
                    return "Java".equals(tokens.get(i).text());
                }
            }
            return false;
        }

        private boolean at(VJavaSyntaxKind k) {
            return peek() == k;
        }

        private void flushTrivia() {
            while (pos < limit && tokens.get(pos).kind().isTrivia()) {
                stack.add(tokens.get(pos++));
            }
        }

        private void bump() {
            flushTrivia();
            if (pos < limit) {
                stack.add(tokens.get(pos++));
            }
        }

        private boolean eat(VJavaSyntaxKind k) {
            if (at(k)) {
                bump();
                return true;
            }
            return false;
        }

        private void expect(VJavaSyntaxKind k) {
            if (!eat(k)) {
                missing();
            }
        }

        private void closeDelim(VJavaSyntaxKind close) {
            if (eat(close)) {
                return;
            }
            start(ERROR);
            while (peek() != null && peek() != close && !(peek() == COLON && nextIsLastSignificant())) {
                bump();
            }
            finish();
            eat(close);
        }

        private void errorToken() {
            start(ERROR);
            bump();
            finish();
        }

        private boolean nextIsLastSignificant() {
            return peek() != null && peekNth(1) == null;
        }

        // ---- Zeilen & Blöcke ----

        private void emitLine(Line l) {
            for (int k = l.start(); k < l.end(); k++) {
                stack.add(tokens.get(k));
            }
        }

        private int extent(int i, int to) {
            Line l = lines.get(i);
            int last = i;
            for (int j = i + 1; j < to; j++) {
                Line m = lines.get(j);
                if (m.blank()) {
                    continue;
                }
                if (m.indent() > l.indent()) {
                    last = j;
                    continue;
                }
                break;
            }
            return last;
        }

        private void parseLines(int from, int to, Ctx ctx) {
            int i = from;
            while (i < to) {
                Line l = lines.get(i);
                if (l.blank()) {
                    emitLine(l);
                    i++;
                    continue;
                }
                enterLine(l);
                flushTrivia();
                boolean unexpectedIndent = ctx == Ctx.ROOT && l.indent() > 0;
                VJavaSyntaxKind first = peek();
                boolean orphanClause = first == ELIF_KW || first == ELSE_KW;
                if (unexpectedIndent || orphanClause) {
                    start(ERROR);
                }
                i = parseStatement(i, to, ctx);
                if (unexpectedIndent || orphanClause) {
                    finish();
                }
            }
        }

        /** Parst die Anweisung in Zeile {@code i} (Cursor steht hinter der Einrückung); liefert die Folgezeile. */
        private int parseStatement(int i, int to, Ctx ctx) {
            Line l = lines.get(i);
            int last = extent(i, to);
            int cp = checkpoint();
            sawMatch = false;
            Header h = header(ctx);
            Ctx blockCtx = h.kind() == ENUM_DECL ? Ctx.ENUM : sawMatch ? Ctx.MATCH : Ctx.BLOCK;
            if (peek() != null) {
                start(ERROR);
                while (peek() != null) {
                    bump();
                }
                finish();
            }
            while (pos < l.end()) {
                stack.add(tokens.get(pos++));
            }
            if (last > i) {
                if (!h.acceptsBlock()) {
                    start(ERROR);
                }
                start(BLOCK);
                parseLines(i + 1, last + 1, blockCtx);
                finish();
                if (!h.acceptsBlock()) {
                    finish();
                }
            }
            int next = last + 1;
            if (h.kind() == IF_STMT) {
                next = parseIfContinuation(next, to, l.indent());
            }
            startAt(cp, h.kind());
            finish();
            return next;
        }

        private int parseIfContinuation(int next, int to, int indent) {
            int cur = next;
            while (true) {
                int k = cur;
                while (k < to && lines.get(k).blank()) {
                    k++;
                }
                if (k >= to || lines.get(k).indent() != indent) {
                    return cur;
                }
                enterLine(lines.get(k));
                VJavaSyntaxKind f = peek();
                if (f != ELIF_KW && f != ELSE_KW) {
                    return cur;
                }
                for (int b = cur; b < k; b++) {
                    emitLine(lines.get(b));
                }
                enterLine(lines.get(k));
                flushTrivia();
                cur = parseStatement(k, to, Ctx.BLOCK);
                if (f == ELSE_KW) {
                    return cur;
                }
            }
        }

        // ---- Anweisungsköpfe ----

        private Header header(Ctx ctx) {
            VJavaSyntaxKind f = peek();
            if (ctx == Ctx.MATCH && canStartExpr(f) && lineHas(FAT_ARROW)) {
                expr(1);
                expect(FAT_ARROW);
                expr(0);
                return new Header(MATCH_ARM, eatOptionalBlockColon());
            }
            if (ctx == Ctx.ENUM && f == IDENT) {
                name();
                if (at(L_PAREN)) {
                    paramList();
                }
                return new Header(ENUM_VARIANT, false);
            }
            if (f == null) {
                return new Header(ERROR, false);
            }
            // '@Java import {...}' bindet eigene Java-Klassen ein.
            if (f == VJavaSyntaxKind.AT && javaImport()) {
                while (peek() != null) {
                    bump();
                }
                return new Header(JAVA_IMPORT_DECL, false);
            }
            switch (f) {
                case MODULE_KW -> {
                    bump();
                    path();
                    return new Header(MODULE_DECL, false);
                }
                case IMPORT_KW -> {
                    bump();
                    path();
                    if (eat(AS_KW)) {
                        name();
                    }
                    return new Header(IMPORT_DECL, false);
                }
                case FROM_KW -> {
                    bump();
                    path();
                    expect(IMPORT_KW);
                    importItem();
                    while (eat(COMMA)) {
                        importItem();
                    }
                    return new Header(FROM_IMPORT_DECL, false);
                }
                case PUB_KW, EXPORT_KW, ASYNC_KW, DEF_KW, RECORD_KW, STRUCT_KW, SEALED_KW, ENUM_KW, LET_KW, VAR_KW -> {
                    return declaration(f);
                }
                case DOLLAR -> {
                    bump();
                    return exprLine();
                }
                case DEFINE_KW, DEFAULT_KW -> {
                    if (peekNth(1) != IDENT) {
                        keyword();
                        return commandArgs();
                    }
                    bump();
                    path();
                    expect(EQ);
                    expr(0);
                    return new Header(DEFINE_DECL, false);
                }
                case LABEL_KW -> {
                    bump();
                    name();
                    if (at(L_PAREN)) {
                        paramList();
                    }
                    return new Header(LABEL_DECL, requiredBlockColon());
                }
                case MENU_KW -> {
                    bump();
                    if (at(IDENT)) {
                        name();
                    } else {
                        eat(STRING);
                    }
                    return new Header(MENU_STMT, requiredBlockColon());
                }
                case IF_KW, ELIF_KW, WHILE_KW -> {
                    bump();
                    expr(0);
                    return new Header(f == IF_KW ? IF_STMT : f == ELIF_KW ? ELIF_CLAUSE : WHILE_STMT,
                            requiredBlockColon());
                }
                case ELSE_KW -> {
                    bump();
                    return new Header(ELSE_CLAUSE, requiredBlockColon());
                }
                case JUMP_KW -> {
                    bump();
                    name();
                    return new Header(JUMP_STMT, false);
                }
                case CALL_KW -> {
                    bump();
                    name();
                    if (at(L_PAREN)) {
                        argList();
                    }
                    return new Header(CALL_STMT, false);
                }
                case RETURN_KW -> {
                    bump();
                    if (canStartExpr(peek())) {
                        expr(0);
                    }
                    return new Header(RETURN_STMT, eatOptionalBlockColon());
                }
                case STRING -> {
                    return say();
                }
                case JAVA_BLOCK, COLON2 -> {
                    if (at(COLON2)) {
                        start(JAVA_DESCRIPTION);
                        while (peek() != null && peek() != JAVA_BLOCK) {
                            bump();
                        }
                        finish();
                    }
                    eat(JAVA_BLOCK);
                    return new Header(JAVA_BLOCK_STMT, false);
                }
                default -> {
                    if (f == IDENT && peekNth(1) == STRING) {
                        start(NAME);
                        bump();
                        finish();
                        return say();
                    }
                    if (canStartExpr(f)) {
                        return exprLine();
                    }
                    if (f.isKeyword()) {
                        keyword();
                        return commandArgs();
                    }
                    while (peek() != null) {
                        bump();
                    }
                    return new Header(ERROR, false);
                }
            }
        }

        private Header declaration(VJavaSyntaxKind first) {
            VJavaSyntaxKind decl = first;
            int n = 0;
            while (decl == PUB_KW || decl == EXPORT_KW || decl == ASYNC_KW || decl == SEALED_KW) {
                decl = peekNth(++n);
            }
            if (first == EXPORT_KW && n == 1 && decl == IDENT) {
                bump();
                name();
                while (eat(COMMA)) {
                    name();
                }
                return new Header(EXPORT_DECL, false);
            }
            eat(PUB_KW);
            eat(EXPORT_KW);
            if (decl == DEF_KW) {
                eat(ASYNC_KW);
                bump();
                name();
                if (at(L_BRACK)) {
                    typeParamList();
                }
                if (at(L_PAREN)) {
                    paramList();
                } else {
                    missing();
                }
                if (at(THIN_ARROW)) {
                    start(RET_TYPE);
                    bump();
                    typeRef();
                    finish();
                }
                if (eat(EQ)) {
                    expr(0);
                }
                return new Header(FN_DECL, eatOptionalBlockColon());
            }
            if (decl == RECORD_KW || decl == STRUCT_KW) {
                bump();
                name();
                if (at(L_BRACK)) {
                    typeParamList();
                }
                if (at(L_PAREN)) {
                    paramList();
                } else {
                    missing();
                }
                return new Header(RECORD_DECL, false);
            }
            if (decl == ENUM_KW) {
                eat(SEALED_KW);
                bump();
                name();
                if (at(L_BRACK)) {
                    typeParamList();
                }
                return new Header(ENUM_DECL, requiredBlockColon());
            }
            if (decl == LET_KW || decl == VAR_KW) {
                bump();
                name();
                if (at(COLON)) {
                    typeAnnotation();
                }
                expect(EQ);
                expr(0);
                return new Header(LET_STMT, eatOptionalBlockColon());
            }
            while (peek() != null) {
                bump();
            }
            return new Header(ERROR, false);
        }

        private Header say() {
            bump();
            while (peek() != null) {
                VJavaSyntaxKind k = peek();
                if (k == IF_KW) {
                    start(MENU_CONDITION);
                    bump();
                    expr(0);
                    finish();
                    eatDisabled();
                    if (at(THIN_ARROW)) {
                        choiceAction();
                    }
                    break;
                }
                if (k == IDENT && isDisabledAt()) {
                    eatDisabled();
                    if (at(THIN_ARROW)) {
                        choiceAction();
                    }
                    break;
                }
                if (k == CALL_KW) {
                    keyword();
                    continue;
                }
                if (k == THIN_ARROW) {
                    choiceAction();
                    break;
                }
                if (k == COLON && nextIsLastSignificant()) {
                    break;
                }
                if (canStartExpr(k)) {
                    expr(0);
                } else {
                    errorToken();
                }
            }
            return new Header(SAY_STMT, eatOptionalBlockColon());
        }

        private boolean isDisabledAt() {
            int i = pos;
            while (i < limit && tokens.get(i).kind().isTrivia()) {
                i++;
            }
            return i < limit && tokens.get(i).kind() == IDENT && "disabled".equals(tokens.get(i).text());
        }

        /** Optionales {@code disabled} hinter einer Menü-Auswahl. */
        private void eatDisabled() {
            if (isDisabledAt()) {
                start(KEYWORD);
                bump();
                finish();
            }
        }

        private void choiceAction() {
            start(CHOICE_ACTION);
            bump();
            if (peek() != null) {
                int cp = checkpoint();
                Header inner = header(Ctx.BLOCK);
                startAt(cp, inner.kind());
                finish();
            } else {
                missing();
            }
            finish();
        }

        private Header exprLine() {
            expr(0);
            if (isCompoundOp(peek()) && peekNth(1) == EQ) {
                bump();
                bump();
                expr(0);
                return new Header(ASSIGN_STMT, eatOptionalBlockColon());
            }
            if (at(EQ)) {
                bump();
                expr(0);
                return new Header(ASSIGN_STMT, eatOptionalBlockColon());
            }
            return commandArgs();
        }

        /** Arithmetischer Operator, der mit {@code =} eine Compound-Zuweisung bildet ({@code +=}). */
        private static boolean isCompoundOp(VJavaSyntaxKind k) {
            return k == PLUS || k == MINUS || k == STAR || k == SLASH || k == PERCENT;
        }

        private Header commandArgs() {
            while (peek() != null) {
                VJavaSyntaxKind k = peek();
                if (k == COLON && nextIsLastSignificant()) {
                    break;
                }
                if (canStartExpr(k)) {
                    expr(0);
                } else if (k == EQ || k == DOLLAR) {
                    bump();
                } else if (k.isKeyword()) {
                    keyword();
                } else {
                    errorToken();
                }
            }
            return new Header(COMMAND_STMT, eatOptionalBlockColon());
        }

        private void keyword() {
            start(KEYWORD);
            bump();
            finish();
        }

        private boolean lineHas(VJavaSyntaxKind kind) {
            for (int i = pos; i < limit; i++) {
                if (tokens.get(i).kind() == kind) {
                    return true;
                }
            }
            return false;
        }

        private boolean requiredBlockColon() {
            if (!eat(COLON)) {
                missing();
            }
            return true;
        }

        private boolean eatOptionalBlockColon() {
            return eat(COLON);
        }

        // ---- Namen, Typen, Parameter ----

        private void name() {
            VJavaSyntaxKind k = peek();
            if (k == IDENT) {
                start(NAME);
                bump();
                finish();
            } else if (k != null && k.isKeyword() && !canStartExpr(k)) {
                start(NAME);
                keyword();
                finish();
            } else {
                missing();
            }
        }

        private void path() {
            start(PATH);
            name();
            while (at(DOT) && peekNth(1) == IDENT) {
                bump();
                name();
            }
            finish();
        }

        private void importItem() {
            start(IMPORT_ITEM);
            name();
            if (eat(AS_KW)) {
                name();
            }
            finish();
        }

        private void typeParamList() {
            start(TYPE_PARAM_LIST);
            bump();
            name();
            while (eat(COMMA)) {
                name();
            }
            closeDelim(R_BRACK);
            finish();
        }

        private void paramList() {
            start(PARAM_LIST);
            bump();
            if (!at(R_PAREN) && peek() != null) {
                param();
                while (eat(COMMA)) {
                    if (at(R_PAREN)) {
                        break;
                    }
                    param();
                }
            }
            closeDelim(R_PAREN);
            finish();
        }

        private void param() {
            start(PARAM);
            name();
            if (at(COLON)) {
                typeAnnotation();
            }
            if (eat(EQ)) {
                expr(0);
            }
            finish();
        }

        private void typeAnnotation() {
            start(TYPE_ANNOTATION);
            bump();
            typeRef();
            finish();
        }

        private void typeRef() {
            if (at(L_PAREN)) {
                start(FN_TYPE);
                bump();
                if (!at(R_PAREN) && peek() != null) {
                    typeRef();
                    while (eat(COMMA)) {
                        typeRef();
                    }
                }
                closeDelim(R_PAREN);
                expect(THIN_ARROW);
                typeRef();
                finish();
            } else if (at(IDENT)) {
                start(PATH_TYPE);
                path();
                if (at(L_BRACK)) {
                    start(TYPE_ARG_LIST);
                    bump();
                    typeRef();
                    while (eat(COMMA)) {
                        typeRef();
                    }
                    closeDelim(R_BRACK);
                    finish();
                }
                finish();
            } else {
                missing();
            }
        }

        // ---- Ausdrücke (Pratt) ----

        private static boolean canStartExpr(VJavaSyntaxKind k) {
            if (k == null) {
                return false;
            }
            return switch (k) {
                case INT_NUMBER, FLOAT_NUMBER, STRING, TRUE_KW, FALSE_KW, IDENT, L_PAREN, L_BRACK, MINUS, BANG,
                     NOT_KW, AWAIT_KW, IF_KW, MATCH_KW -> true;
                default -> false;
            };
        }

        private static int infixBp(VJavaSyntaxKind k) {
            if (k == FAT_ARROW) {
                return 1;
            }
            if (k == PIPE2) {
                return 2;
            }
            if (k == AMP2) {
                return 3;
            }
            if (k == EQ2 || k == NEQ) {
                return 4;
            }
            if (k == LT || k == LTEQ || k == GT || k == GTEQ) {
                return 5;
            }
            if (k == PLUS || k == MINUS) {
                return 6;
            }
            if (k == STAR || k == SLASH || k == PERCENT) {
                return 7;
            }
            return 0;
        }

        private void expr(int minBp) {
            VJavaSyntaxKind f = peek();
            if (!canStartExpr(f)) {
                missing();
                return;
            }
            flushTrivia();
            int cp = checkpoint();
            switch (f) {
                case INT_NUMBER, FLOAT_NUMBER, STRING, TRUE_KW, FALSE_KW -> {
                    start(LITERAL);
                    bump();
                    finish();
                }
                case IDENT -> {
                    start(NAME_REF);
                    bump();
                    finish();
                }
                case L_PAREN -> {
                    start(PAREN_EXPR);
                    bump();
                    if (!at(R_PAREN) && peek() != null) {
                        parenItem();
                        while (eat(COMMA)) {
                            if (at(R_PAREN)) {
                                break;
                            }
                            parenItem();
                        }
                    }
                    closeDelim(R_PAREN);
                    finish();
                }
                case L_BRACK -> {
                    start(LIST_EXPR);
                    bump();
                    if (!at(R_BRACK) && peek() != null) {
                        expr(0);
                        while (eat(COMMA)) {
                            if (at(R_BRACK)) {
                                break;
                            }
                            expr(0);
                        }
                    }
                    closeDelim(R_BRACK);
                    finish();
                }
                case IF_KW -> {
                    start(IF_EXPR);
                    bump();
                    expr(0);
                    expect(THEN_KW);
                    expr(0);
                    expect(ELSE_KW);
                    expr(0);
                    finish();
                }
                case MATCH_KW -> {
                    start(MATCH_EXPR);
                    bump();
                    expr(0);
                    finish();
                    sawMatch = true;
                }
                default -> {
                    start(PREFIX_EXPR);
                    bump();
                    expr(PREFIX_BP);
                    finish();
                }
            }
            while (true) {
                VJavaSyntaxKind op = peek();
                if (op == null) {
                    return;
                }
                if (op == L_PAREN) {
                    startAt(cp, CALL_EXPR);
                    argList();
                    finish();
                } else if (op == DOT) {
                    startAt(cp, FIELD_EXPR);
                    bump();
                    name();
                    finish();
                } else if (op == L_BRACK) {
                    startAt(cp, INDEX_EXPR);
                    bump();
                    expr(0);
                    closeDelim(R_BRACK);
                    finish();
                } else {
                    int bp = infixBp(op);
                    if (bp <= minBp || (isCompoundOp(op) && peekNth(1) == EQ)) {
                        return;
                    }
                    startAt(cp, op == FAT_ARROW ? LAMBDA_EXPR : BIN_EXPR);
                    bump();
                    expr(op == FAT_ARROW ? 0 : bp);
                    finish();
                }
            }
        }

        private void parenItem() {
            expr(0);
            if (at(COLON)) {
                typeAnnotation();
            }
        }

        private void argList() {
            start(ARG_LIST);
            bump();
            if (!at(R_PAREN) && peek() != null) {
                arg();
                while (eat(COMMA)) {
                    if (at(R_PAREN)) {
                        break;
                    }
                    arg();
                }
            }
            closeDelim(R_PAREN);
            finish();
        }

        private void arg() {
            start(ARG);
            if (at(IDENT) && peekNth(1) == EQ) {
                name();
                bump();
            }
            expr(0);
            finish();
        }
    }
}
