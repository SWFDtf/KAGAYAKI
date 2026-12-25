package de.swfdtf.vjava.plugin.parser;

import com.intellij.lang.ASTNode;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiParser;
import com.intellij.psi.tree.IElementType;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaStubTypes;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * PSI parser of vJava scripts.
 *
 * <p>The language is line- and indentation-based: a line that ends with a colon opens a block of deeper indented
 * lines. The parser builds a faithful, lossless tree on top of the lexer tokens:
 * file, declarations ({@code label}, {@code screen}, {@code def}, {@code record}, {@code object3d}, {@code room3d},
 * ...), statements with nested {@code BLOCK} nodes, {@code if} chains, {@code menu} with {@code MENU_CHOICE}s,
 * dialogue lines, assignments, jumps, Java blocks, and {@code EXPRESSION}/{@code STRING_LITERAL} children. It never
 * fails: unknown lines become {@code UNKNOWN_STATEMENT} nodes and unterminated constructs end at the next line.</p>
 */
public final class VJavaPsiParser implements PsiParser {

    private static final Set<String> WIDGETS = Set.of(
            "modal", "zorder", "key", "timer", "vbox", "hbox", "grid", "gridbox", "fixed", "frame", "window",
            "viewport", "vpgrid", "imagemap", "draggroup", "side", "text", "textbutton", "button", "imagebutton",
            "bar", "vbar", "slider", "input", "hotspot", "hotbar", "drag", "mousearea", "custom", "add", "use",
            "for", "flexbox", "cssgrid", "selectbox", "checkbox", "toggleswitch", "tabpanel", "tab", "transition");

    /** Identifier-led commands that are followed by a string but are no dialogue lines. */
    private static final Set<String> COMMANDS = Set.of(
            "include", "config", "import", "extend", "preload", "spawn", "on_event", "spawn3d");

    private static final Set<String> EOF_KEYWORDS = Set.of("return", "pass");

    private static final Set<String> MODIFIERS = Set.of("export", "pub", "sealed", "async", "gen");

    private enum Context { NORMAL, MENU, SCREEN }

    @Override
    public @NotNull ASTNode parse(@NotNull IElementType root, @NotNull PsiBuilder builder) {
        PsiBuilder.Marker file = builder.mark();
        new Run(builder).statements(-1, Context.NORMAL);
        file.done(root);
        return builder.getTreeBuilt();
    }

    /** State of one parse run. */
    private static final class Run {
        private final PsiBuilder b;
        private final CharSequence text;

        Run(PsiBuilder b) {
            this.b = b;
            this.text = b.getOriginalText();
        }

        // ---------------------------------------------------------------------------------------------------------
        // Line and indentation helpers
        // ---------------------------------------------------------------------------------------------------------

        private boolean firstOnLine() {
            int i = b.getCurrentOffset() - 1;
            while (i >= 0 && (text.charAt(i) == ' ' || text.charAt(i) == '\t' || text.charAt(i) == '\f')) {
                i--;
            }
            return i < 0 || text.charAt(i) == '\n' || text.charAt(i) == '\r';
        }

        private int indent() {
            int start = b.getCurrentOffset();
            int i = start;
            while (i > 0 && text.charAt(i - 1) != '\n' && text.charAt(i - 1) != '\r') {
                i--;
            }
            int col = 0;
            for (int k = i; k < start; k++) {
                col += text.charAt(k) == '\t' ? 4 : 1;
            }
            return col;
        }

        private boolean atKeyword(String word) {
            return b.getTokenType() == VJavaTokenTypes.KEYWORD && word.equals(b.getTokenText());
        }

        private boolean sameLine() {
            return !b.eof() && !firstOnLine();
        }

        /** Number of tokens left on the current line and whether the last one is a colon. */
        private int[] scanLine() {
            PsiBuilder.Marker m = b.mark();
            int n = 0;
            boolean colon = false;
            int arrow = -1;
            int depth = 0;
            boolean first = true;
            while (!b.eof() && (first || !firstOnLine())) {
                first = false;
                IElementType t = b.getTokenType();
                if (t == VJavaTokenTypes.LPAREN || t == VJavaTokenTypes.LBRACKET) {
                    depth++;
                } else if (t == VJavaTokenTypes.RPAREN || t == VJavaTokenTypes.RBRACKET) {
                    depth--;
                } else if (t == VJavaTokenTypes.ARROW && depth <= 0 && arrow < 0) {
                    arrow = n;
                }
                colon = t == VJavaTokenTypes.COLON;
                n++;
                b.advanceLexer();
            }
            m.rollbackTo();
            return new int[] {n, colon ? 1 : 0, arrow};
        }

        // ---------------------------------------------------------------------------------------------------------
        // Statement lists
        // ---------------------------------------------------------------------------------------------------------

        void statements(int parentIndent, Context ctx) {
            int blockIndent = -1;
            while (!b.eof()) {
                if (!firstOnLine()) {
                    // continuation tokens that no statement consumed: keep the tree lossless
                    PsiBuilder.Marker m = b.mark();
                    b.advanceLexer();
                    m.done(VJavaElementTypes.UNKNOWN_STATEMENT);
                    continue;
                }
                int ind = indent();
                if (ind <= parentIndent) {
                    return;
                }
                if (blockIndent < 0) {
                    blockIndent = ind;
                }
                statement(ind, ctx);
            }
        }

        /** Parses the indented block after a header line that ended with a colon. */
        private void blockIfAny(int headerIndent, Context ctx) {
            if (b.eof() || !firstOnLine() || indent() <= headerIndent) {
                return;
            }
            PsiBuilder.Marker block = b.mark();
            statements(headerIndent, ctx);
            block.done(VJavaElementTypes.BLOCK);
        }

        private void statement(int ind, Context ctx) {
            IElementType t = b.getTokenType();
            String word = b.getTokenText();
            String declared = codeDeclaration();
            if (declared != null) {
                declaration(ind, VJavaStubTypes.forCodeKeyword(declared), declared);
            } else if (t == VJavaTokenTypes.JAVA_BLOCK_START || t == VJavaTokenTypes.DOC_PREFIX) {
                javaBlock();
            } else if (t == VJavaTokenTypes.DOLLAR) {
                assignment();
            } else if (t == VJavaTokenTypes.STRING || t == VJavaTokenTypes.STRING_PREFIX) {
                if (ctx == Context.MENU) {
                    menuChoice(ind);
                } else {
                    dialogue();
                }
            } else if (t == VJavaTokenTypes.IDENTIFIER && "while".equals(word)) {
                whileStatement(ind, ctx);
            } else if (t == VJavaTokenTypes.IDENTIFIER && EOF_KEYWORDS.contains(word)) {
                keywordStatement(ind, word, ctx);
            } else if (t == VJavaTokenTypes.IDENTIFIER && !COMMANDS.contains(word) && speakerLine()) {
                dialogue();
            } else if (t == VJavaTokenTypes.KEYWORD) {
                keywordStatement(ind, word, ctx);
            } else if (t == VJavaTokenTypes.ANNOTATION) {
                if (ctx == Context.SCREEN) {
                    generic(ind, VJavaElementTypes.WIDGET_STATEMENT, ctx);
                } else {
                    generic(ind, VJavaElementTypes.COMMAND_STATEMENT, ctx);
                }
            } else if (t == VJavaTokenTypes.IDENTIFIER || t == VJavaTokenTypes.PREDEFINED
                    || t == VJavaTokenTypes.BUILTIN_TYPE || t == VJavaTokenTypes.NUMBER) {
                generic(ind, VJavaElementTypes.COMMAND_STATEMENT, ctx);
            } else {
                PsiBuilder.Marker m = b.mark();
                consumeLine();
                m.done(VJavaElementTypes.UNKNOWN_STATEMENT);
            }
        }

        /**
         * Keyword of a function or type declaration ({@code def}, {@code record}, ...) starting this line, optionally
         * behind annotations and modifiers, or an indented (local) {@code label}; {@code null} for any other line.
         */
        private String codeDeclaration() {
            PsiBuilder.Marker m = b.mark();
            boolean first = true;
            String keyword = null;
            while (!b.eof() && (first || !firstOnLine())) {
                first = false;
                IElementType t = b.getTokenType();
                String word = b.getTokenText();
                if (t == VJavaTokenTypes.ANNOTATION) {
                    b.advanceLexer();
                    if (sameLine() && b.getTokenType() == VJavaTokenTypes.LPAREN) {
                        int depth = 1;
                        b.advanceLexer();
                        while (sameLine() && depth > 0) {
                            if (b.getTokenType() == VJavaTokenTypes.LPAREN) {
                                depth++;
                            } else if (b.getTokenType() == VJavaTokenTypes.RPAREN) {
                                depth--;
                            }
                            b.advanceLexer();
                        }
                    }
                    continue;
                }
                if (MODIFIERS.contains(word)) {
                    b.advanceLexer();
                    continue;
                }
                if ("label".equals(word) || VJavaStubTypes.forCodeKeyword(word) != null) {
                    b.advanceLexer();
                    if (sameLine() && (b.getTokenType() == VJavaTokenTypes.IDENTIFIER
                            || b.getTokenType() == VJavaTokenTypes.KEYWORD
                            || b.getTokenType() == VJavaTokenTypes.BUILTIN_TYPE)) {
                        keyword = word;
                    }
                }
                break;
            }
            m.rollbackTo();
            return keyword;
        }

        /** {@code speaker [attributes] "text"}: identifiers followed by a string on the same line. */
        private boolean speakerLine() {
            PsiBuilder.Marker m = b.mark();
            while (sameLineOrFirst() && b.getTokenType() == VJavaTokenTypes.IDENTIFIER) {
                b.advanceLexer();
            }
            boolean dialogue = sameLine() && b.getTokenType() == VJavaTokenTypes.STRING;
            m.rollbackTo();
            return dialogue;
        }

        private boolean sameLineOrFirst() {
            return !b.eof();
        }

        private void keywordStatement(int ind, String word, Context ctx) {
            // declarations are top-level only; a nested 'default' (match/case) or 'image' is an ordinary command
            IElementType decl = ind == 0 ? VJavaStubTypes.forKeyword(word) : null;
            if (decl != null) {
                declaration(ind, decl, word);
                return;
            }
            switch (word) {
                case "menu" -> menu(ind);
                case "if" -> ifStatement(ind, ctx);
                case "while" -> whileStatement(ind, ctx);
                case "jump" -> simple(VJavaElementTypes.JUMP_STATEMENT);
                case "call" -> simple(VJavaElementTypes.CALL_STATEMENT);
                case "return" -> simple(VJavaElementTypes.RETURN_STATEMENT);
                case "timeout" -> {
                    if (ctx == Context.MENU) {
                        simple(VJavaElementTypes.MENU_TIMEOUT);
                    } else {
                        generic(ind, VJavaElementTypes.COMMAND_STATEMENT, ctx);
                    }
                }
                default -> {
                    if (ctx == Context.SCREEN && WIDGETS.contains(word)) {
                        generic(ind, VJavaElementTypes.WIDGET_STATEMENT, ctx);
                    } else {
                        generic(ind, VJavaElementTypes.COMMAND_STATEMENT, ctx);
                    }
                }
            }
        }

        // ---------------------------------------------------------------------------------------------------------
        // Statements
        // ---------------------------------------------------------------------------------------------------------

        private void consumeLine() {
            b.advanceLexer();
            while (sameLine()) {
                b.advanceLexer();
            }
        }

        private void stringLiteral() {
            PsiBuilder.Marker m = b.mark();
            if (b.getTokenType() == VJavaTokenTypes.STRING_PREFIX) {
                b.advanceLexer();
            }
            int end = b.getCurrentOffset();
            while (b.getTokenType() == VJavaTokenTypes.STRING && b.getCurrentOffset() == end) {
                end = b.getCurrentOffset() + b.getTokenText().length();
                b.advanceLexer();
            }
            m.done(VJavaElementTypes.STRING_LITERAL);
        }

        /** Consumes tokens through the current line up to {@code limit} (exclusive). */
        private void tokens(int limit) {
            for (int i = 0; i < limit && !b.eof(); i++) {
                b.advanceLexer();
            }
        }

        private void expression(int count) {
            if (count <= 0) {
                return;
            }
            PsiBuilder.Marker m = b.mark();
            int consumed = 0;
            while (consumed < count && !b.eof()) {
                if (b.getTokenType() == VJavaTokenTypes.STRING
                        || b.getTokenType() == VJavaTokenTypes.STRING_PREFIX) {
                    int before = consumed;
                    PsiBuilder.Marker s = b.mark();
                    if (b.getTokenType() == VJavaTokenTypes.STRING_PREFIX) {
                        b.advanceLexer();
                        consumed++;
                    }
                    int end = b.getCurrentOffset();
                    while (consumed < count && b.getTokenType() == VJavaTokenTypes.STRING
                            && b.getCurrentOffset() == end) {
                        end = b.getCurrentOffset() + b.getTokenText().length();
                        b.advanceLexer();
                        consumed++;
                    }
                    s.done(VJavaElementTypes.STRING_LITERAL);
                    if (before == consumed) {
                        break;
                    }
                } else {
                    b.advanceLexer();
                    consumed++;
                }
            }
            m.done(VJavaElementTypes.EXPRESSION);
        }

        /** Expression for the rest of the line, stopping before a final block colon and optionally before ->. */
        private void restExpression(boolean stopAtArrow) {
            int[] line = scanLine();
            int n = line[0];
            if (stopAtArrow && line[2] >= 0) {
                n = line[2];
            } else if (line[1] == 1) {
                n--;
            }
            expression(n);
        }

        private void trailingColonAndBlock(int ind, Context ctx) {
            if (sameLine() && b.getTokenType() == VJavaTokenTypes.COLON) {
                b.advanceLexer();
                blockIfAny(ind, ctx);
            }
        }

        private void javaBlock() {
            PsiBuilder.Marker m = b.mark();
            if (b.getTokenType() == VJavaTokenTypes.DOC_PREFIX) {
                b.advanceLexer();
            }
            if (!b.eof() && b.getTokenType() == VJavaTokenTypes.JAVA_BLOCK_START) {
                b.advanceLexer();
            }
            while (!b.eof() && b.getTokenType() != VJavaTokenTypes.JAVA_BLOCK_END) {
                b.advanceLexer();
            }
            if (!b.eof()) {
                b.advanceLexer();
            } else {
                b.error("Unterminated Java block, '}<<' expected");
            }
            m.done(VJavaElementTypes.JAVA_BLOCK);
        }

        private void assignment() {
            PsiBuilder.Marker m = b.mark();
            b.advanceLexer();
            int[] line = scanLine();
            int eq = -1;
            PsiBuilder.Marker probe = b.mark();
            for (int i = 0; i < line[0]; i++) {
                if (b.getTokenType() == VJavaTokenTypes.OPERATION_SIGN && "=".equals(b.getTokenText())) {
                    eq = i;
                    break;
                }
                b.advanceLexer();
            }
            probe.rollbackTo();
            if (eq >= 0) {
                tokens(eq + 1);
                expression(line[0] - eq - 1);
            } else {
                expression(line[0]);
            }
            m.done(VJavaElementTypes.ASSIGNMENT_STATEMENT);
        }

        private void dialogue() {
            PsiBuilder.Marker m = b.mark();
            while (b.getTokenType() == VJavaTokenTypes.IDENTIFIER) {
                b.advanceLexer();
            }
            stringLiteral();
            while (sameLine()) {
                b.advanceLexer();
            }
            m.done(VJavaElementTypes.DIALOGUE_STATEMENT);
        }

        private void simple(IElementType type) {
            PsiBuilder.Marker m = b.mark();
            b.advanceLexer();
            while (sameLine()) {
                if (b.getTokenType() == VJavaTokenTypes.STRING
                        || b.getTokenType() == VJavaTokenTypes.STRING_PREFIX) {
                    stringLiteral();
                } else {
                    b.advanceLexer();
                }
            }
            m.done(type);
        }

        private void generic(int ind, IElementType type, Context ctx) {
            PsiBuilder.Marker m = b.mark();
            boolean block = false;
            b.advanceLexer();
            while (sameLine()) {
                IElementType t = b.getTokenType();
                if (t == VJavaTokenTypes.STRING || t == VJavaTokenTypes.STRING_PREFIX) {
                    stringLiteral();
                } else if (t == VJavaTokenTypes.COLON && scanLine()[0] == 1) {
                    b.advanceLexer();
                    block = true;
                } else {
                    b.advanceLexer();
                }
            }
            if (block) {
                blockIfAny(ind, ctx == Context.MENU ? Context.NORMAL : ctx);
            }
            m.done(type);
        }

        private void declaration(int ind, IElementType type, String keyword) {
            PsiBuilder.Marker m = b.mark();
            // Advance past any leading annotations / modifiers to the declaring keyword itself
            while (sameLineOrFirst() && !keyword.equals(b.getTokenText())) {
                b.advanceLexer();
            }
            if (!b.eof()) {
                b.advanceLexer();
            }
            boolean block = false;
            while (sameLine()) {
                IElementType t = b.getTokenType();
                if (t == VJavaTokenTypes.STRING || t == VJavaTokenTypes.STRING_PREFIX) {
                    stringLiteral();
                } else if (t == VJavaTokenTypes.OPERATION_SIGN && "=".equals(b.getTokenText())) {
                    b.advanceLexer();
                    restExpression(false);
                } else if (t == VJavaTokenTypes.COLON && scanLine()[0] == 1) {
                    b.advanceLexer();
                    block = true;
                } else {
                    b.advanceLexer();
                }
            }
            if (block) {
                blockIfAny(ind, keyword.equals("screen") ? Context.SCREEN : Context.NORMAL);
            }
            m.done(type);
        }

        private void whileStatement(int ind, Context ctx) {
            PsiBuilder.Marker m = b.mark();
            b.advanceLexer();
            restExpression(false);
            trailingColonAndBlock(ind, inner(ctx));
            m.done(VJavaElementTypes.WHILE_STATEMENT);
        }

        private static Context inner(Context ctx) {
            return ctx == Context.MENU ? Context.NORMAL : ctx;
        }

        private void ifStatement(int ind, Context ctx) {
            PsiBuilder.Marker chain = b.mark();
            branch(ind, VJavaElementTypes.IF_BRANCH, true, ctx);
            while (!b.eof() && firstOnLine() && indent() == ind) {
                if (atKeyword("elif")) {
                    branch(ind, VJavaElementTypes.ELIF_BRANCH, true, ctx);
                } else if (atKeyword("else")) {
                    branch(ind, VJavaElementTypes.ELSE_BRANCH, false, ctx);
                    break;
                } else {
                    break;
                }
            }
            chain.done(VJavaElementTypes.IF_STATEMENT);
        }

        private void branch(int ind, IElementType type, boolean condition, Context ctx) {
            PsiBuilder.Marker m = b.mark();
            b.advanceLexer();
            if (condition) {
                restExpression(false);
            }
            trailingColonAndBlock(ind, inner(ctx));
            m.done(type);
        }

        private void menu(int ind) {
            PsiBuilder.Marker m = b.mark();
            b.advanceLexer();
            if (sameLine() && (b.getTokenType() == VJavaTokenTypes.STRING
                    || b.getTokenType() == VJavaTokenTypes.STRING_PREFIX)) {
                stringLiteral();
            }
            if (sameLine() && b.getTokenType() == VJavaTokenTypes.COLON) {
                b.advanceLexer();
                blockIfAny(ind, Context.MENU);
            } else {
                while (sameLine()) {
                    b.advanceLexer();
                }
            }
            m.done(VJavaElementTypes.MENU);
        }

        private void menuChoice(int ind) {
            PsiBuilder.Marker m = b.mark();
            stringLiteral();
            while (sameLine()) {
                IElementType t = b.getTokenType();
                if (atKeyword("if")) {
                    b.advanceLexer();
                    restExpression(true);
                } else if (t == VJavaTokenTypes.ARROW) {
                    b.advanceLexer();
                    if (atKeyword("jump")) {
                        b.advanceLexer();
                    }
                    while (sameLine()) {
                        b.advanceLexer();
                    }
                } else if (t == VJavaTokenTypes.COLON && scanLine()[0] == 1) {
                    b.advanceLexer();
                    blockIfAny(ind, Context.NORMAL);
                } else {
                    b.advanceLexer();
                }
            }
            m.done(VJavaElementTypes.MENU_CHOICE);
        }
    }
}
