package de.swfdtf.vjava.plugin.annotator;

import com.intellij.lang.ASTNode;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import de.swfdtf.parser.CodexLinkTokenizer;
import de.swfdtf.parser.DialogueBeatTokenizer;
import de.swfdtf.parser.DialogueMarkupParser;
import de.swfdtf.parser.ModalLexer;
import de.swfdtf.vjava.plugin.highlighting.VJavaSyntaxHighlighter;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AST-driven sub-highlighter for vJava {@code STRING_LITERAL} nodes.
 *
 * <p>Delegates to the KAGAYAKI engine's own lossless parsers ({@link DialogueMarkupParser},
 * {@link DialogueBeatTokenizer}, {@link CodexLinkTokenizer}, and {@link ModalLexer}) so IDE
 * highlighting matches runtime semantics exactly:</p>
 * <ul>
 *   <li>Raw/regex strings ({@code r"…"}, {@code regex"…"}) skip dialogue markup &amp; interpolation</li>
 *   <li>Hex color strings ({@code "#58a6ff"}, {@code color"#ff8800"}) highlight as {@code HEX_COLOR}</li>
 *   <li>Escapes ({@code \n}, {@code \t}, {@code \r}, {@code \\}, {@code \"}, {@code \'}, {@code [[}, {@code {{})</li>
 *   <li>Nested {@code [expr]} interpolations (via {@link ModalLexer})</li>
 *   <li>Inline tags ({@code {b}…{/b}}, {@code {color=#58a6ff}}) with {@code MARKUP_TAG}, {@code MARKUP_ATTRIBUTE},
 *       and localized warnings for unbalanced tags in dialogue/UI strings</li>
 *   <li>Dialogue beats ({@code [beat 400ms]}, {@code [breath]}, {@code [overlap +150ms]}, {@code [cut]})</li>
 *   <li>Codex &amp; evidence links ({@code [[codex:id|Text]]}, {@code [[ev:id]]})</li>
 *   <li>ICU plural/select keywords ({@code {n, plural, =0 {…} one {…} other {#}}})</li>
 * </ul>
 */
public final class VJavaStringAnnotator implements Annotator {

    private static final Pattern HEX_COLOR = Pattern.compile("^#(?:[0-9a-fA-F]{3,4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$");
    private static final Pattern VALID_BACKSLASH = Pattern.compile("\\\\[ntrb\\\\\"'0\\[{]|\\\\x[0-9a-fA-F]{2}|\\\\u[0-9a-fA-F]{4}");
    private static final Pattern ANY_BACKSLASH = Pattern.compile("\\\\.");
    private static final Pattern ICU_BLOCK = Pattern.compile(
            "\\{\\s*([A-Za-z_][A-Za-z0-9_.]*)\\s*,\\s*(plural|selectordinal|select)\\b");
    private static final Pattern ICU_BRANCH = Pattern.compile(
            "(?:(=-?\\d+|\\b(?:zero|one|two|few|many|other)\\b)\\s*(?=\\{))|(#)");
    private static final Set<String> CORE_EXPR_KEYWORDS = Set.of(
            "true", "false", "null", "None", "and", "or", "not", "in", "between", "if", "then", "else");
    private static final Set<String> UI_TEXT_WIDGETS = Set.of("text", "textbutton", "label", "button");

    @Override
    public void annotate(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
        ASTNode node = element.getNode();
        if (node == null || node.getElementType() != VJavaElementTypes.STRING_LITERAL) {
            return;
        }

        String fullText = element.getText();
        int elemStart = element.getTextRange().getStartOffset();

        String prefix = "";
        ASTNode prefixNode = node.findChildByType(VJavaTokenTypes.STRING_PREFIX);
        if (prefixNode != null) {
            prefix = prefixNode.getText();
        }
        int afterPrefix = prefix.length();
        if (afterPrefix >= fullText.length()) {
            return;
        }

        String bodyPart = fullText.substring(afterPrefix);
        int quoteLen;
        boolean terminated;
        boolean isSingleQuoted = false;
        if (bodyPart.startsWith("\"\"\"")) {
            quoteLen = 3;
            terminated = bodyPart.length() >= 6 && bodyPart.endsWith("\"\"\"");
        } else if (bodyPart.startsWith("\"")) {
            quoteLen = 1;
            terminated = bodyPart.length() >= 2 && bodyPart.endsWith("\"");
        } else if (bodyPart.startsWith("'")) {
            quoteLen = 1;
            isSingleQuoted = true;
            terminated = bodyPart.length() >= 2 && bodyPart.endsWith("'");
        } else {
            return;
        }

        int innerRelStart = afterPrefix + quoteLen;
        int innerRelEnd = terminated ? fullText.length() - quoteLen : fullText.length();
        if (innerRelEnd <= innerRelStart) {
            return;
        }
        String inner = fullText.substring(innerRelStart, innerRelEnd);
        int innerBaseOffset = elemStart + innerRelStart;

        // Raw / regex strings do not interpret dialogue markup or interpolations
        if ("r".equals(prefix) || "regex".equals(prefix)) {
            return;
        }

        // Single-quoted strings only highlight backslash escapes
        if (isSingleQuoted) {
            annotateBackslashEscapes(inner, innerBaseOffset, holder);
            return;
        }

        // Hex color string literals such as "#58a6ff" or color"#ff8800"
        if ("color".equals(prefix) || HEX_COLOR.matcher(inner).matches()) {
            if (HEX_COLOR.matcher(inner).matches()) {
                applyKey(TextRange.create(innerBaseOffset, innerBaseOffset + inner.length()),
                        VJavaSyntaxHighlighter.HEX_COLOR, holder);
            }
            return;
        }

        annotateBackslashEscapes(inner, innerBaseOffset, holder);

        // 1. Codex & evidence links [[codex:id|Text]] / [[ev:id]]
        List<TextRange> reservedRanges = new ArrayList<>();
        for (CodexLinkTokenizer.Token tok : CodexLinkTokenizer.tokenize(inner)) {
            if (tok instanceof CodexLinkTokenizer.Link link) {
                TextRange range = TextRange.create(innerBaseOffset + link.start(), innerBaseOffset + link.end());
                applyKey(range, VJavaSyntaxHighlighter.CODEX_LINK, holder);
                reservedRanges.add(TextRange.create(link.start(), link.end()));
            }
        }

        // 2. Dialogue beats [beat 400ms], [breath], [overlap +150ms], [cut]
        DialogueBeatTokenizer.Result beatResult = DialogueBeatTokenizer.tokenize(inner);
        for (DialogueBeatTokenizer.Beat beat : beatResult.beats()) {
            TextRange range = TextRange.create(
                    innerBaseOffset + beat.sourceStart(), innerBaseOffset + beat.sourceEnd());
            applyKey(range, VJavaSyntaxHighlighter.DIALOGUE_BEAT, holder);
            reservedRanges.add(TextRange.create(beat.sourceStart(), beat.sourceEnd()));
        }

        // 3. Inline markup AST, nested interpolations, and ICU message blocks
        DialogueMarkupParser.Result markup = DialogueMarkupParser.parse(inner);
        annotateMarkupNodes(markup.nodes(), inner, innerBaseOffset, reservedRanges, holder);

        // 4. Localized markup diagnostics only on dialogue / UI display text (not actions or paths)
        if (terminated && isDisplayTextString(element)) {
            for (DialogueMarkupParser.Diagnostic diag : markup.diagnostics()) {
                int start = innerBaseOffset + diag.offset();
                int end = Math.min(innerBaseOffset + inner.length(), start + Math.max(1, diag.length()));
                if (end > start) {
                    holder.newAnnotation(HighlightSeverity.WARNING, diag.message())
                            .range(TextRange.create(start, end))
                            .create();
                }
            }
        }
    }

    private static void annotateMarkupNodes(@NotNull List<DialogueMarkupParser.Node> nodes,
                                            @NotNull String inner,
                                            int baseOffset,
                                            @NotNull List<TextRange> reservedRanges,
                                            @NotNull AnnotationHolder holder) {
        for (DialogueMarkupParser.Node node : nodes) {
            if (node instanceof DialogueMarkupParser.Text textNode) {
                annotateTextEscapesAndIcu(inner, textNode.start(), textNode.end(), baseOffset, holder);
            } else if (node instanceof DialogueMarkupParser.Interpolation interp) {
                if (!overlaps(reservedRanges, interp.start(), interp.end())) {
                    annotateInterpolation(inner, interp, baseOffset, holder);
                }
            } else if (node instanceof DialogueMarkupParser.Cue cue) {
                annotateTagSpan(inner, cue.start(), cue.end(), cue.argument(), baseOffset, holder);
            } else if (node instanceof DialogueMarkupParser.Tag tag) {
                annotateTagSpan(inner, tag.start(), tag.openEnd(), tag.argument(), baseOffset, holder);
                annotateMarkupNodes(tag.children(), inner, baseOffset, reservedRanges, holder);
                if (tag.closed()) {
                    applyKey(TextRange.create(baseOffset + tag.closeStart(), baseOffset + tag.end()),
                            VJavaSyntaxHighlighter.MARKUP_TAG, holder);
                }
            }
        }
    }

    private static void annotateTextEscapesAndIcu(@NotNull String inner,
                                                  int from,
                                                  int to,
                                                  int baseOffset,
                                                  @NotNull AnnotationHolder holder) {
        String slice = inner.substring(from, to);
        // Highlight [[ and {{ escapes inside raw text spans
        for (int i = 0; i + 1 < slice.length(); i++) {
            if ((slice.charAt(i) == '[' && slice.charAt(i + 1) == '[')
                    || (slice.charAt(i) == '{' && slice.charAt(i + 1) == '{')) {
                int abs = baseOffset + from + i;
                applyKey(TextRange.create(abs, abs + 2), VJavaSyntaxHighlighter.STRING_ESCAPE, holder);
                i++;
            }
        }
        // Highlight ICU plural / select / selectordinal constructs
        Matcher icu = ICU_BLOCK.matcher(slice);
        while (icu.find()) {
            applyKey(TextRange.create(baseOffset + from + icu.start(1), baseOffset + from + icu.end(1)),
                    VJavaSyntaxHighlighter.INTERPOLATION, holder);
            applyKey(TextRange.create(baseOffset + from + icu.start(2), baseOffset + from + icu.end(2)),
                    VJavaSyntaxHighlighter.ICU_KEYWORD, holder);
            int braceEnd = findMatchingBrace(slice, icu.start());
            if (braceEnd > icu.end()) {
                Matcher branch = ICU_BRANCH.matcher(slice).region(icu.end(), braceEnd);
                while (branch.find()) {
                    int g = branch.group(1) != null ? 1 : 2;
                    applyKey(TextRange.create(baseOffset + from + branch.start(g), baseOffset + from + branch.end(g)),
                            VJavaSyntaxHighlighter.ICU_KEYWORD, holder);
                }
            }
        }
    }

    private static void annotateInterpolation(@NotNull String inner,
                                              @NotNull DialogueMarkupParser.Interpolation interp,
                                              int baseOffset,
                                              @NotNull AnnotationHolder holder) {
        int absStart = baseOffset + interp.start();
        int absEnd = baseOffset + interp.end();
        applyKey(TextRange.create(absStart, absStart + 1), VJavaSyntaxHighlighter.INTERPOLATION, holder);
        if (absEnd - absStart >= 2) {
            applyKey(TextRange.create(absEnd - 1, absEnd), VJavaSyntaxHighlighter.INTERPOLATION, holder);
        }

        String expr = interp.expression();
        int exprBase = absStart + 1;
        ModalLexer.Result lex = ModalLexer.lex("[" + expr + "]");
        List<ModalLexer.Token> tokens = lex.tokens();
        for (int i = 1; i + 1 < tokens.size(); i++) {
            ModalLexer.Token t = tokens.get(i);
            int s = exprBase + t.start() - 1;
            int e = exprBase + t.end() - 1;
            if (s < exprBase || e > exprBase + expr.length()) {
                continue;
            }
            TextRange r = TextRange.create(s, e);
            switch (t.kind()) {
                case NUMBER -> applyKey(r, VJavaSyntaxHighlighter.NUMBER, holder);
                case STRING_OPEN, STRING_TEXT, STRING_CLOSE -> applyKey(r, VJavaSyntaxHighlighter.STRING, holder);
                case STRING_ESCAPE -> applyKey(r, VJavaSyntaxHighlighter.STRING_ESCAPE, holder);
                case OPERATOR -> applyKey(r, VJavaSyntaxHighlighter.OPERATION_SIGN, holder);
                case WORD -> {
                    if (CORE_EXPR_KEYWORDS.contains(t.text())) {
                        applyKey(r, VJavaSyntaxHighlighter.KEYWORD, holder);
                    } else if (i + 1 < tokens.size() && "(".equals(tokens.get(i + 1).text())) {
                        applyKey(r, VJavaSyntaxHighlighter.FUNCTION_CALL, holder);
                    } else {
                        applyKey(r, VJavaSyntaxHighlighter.INTERPOLATION, holder);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void annotateTagSpan(@NotNull String inner,
                                        int start,
                                        int end,
                                        String argument,
                                        int baseOffset,
                                        @NotNull AnnotationHolder holder) {
        if (argument == null) {
            applyKey(TextRange.create(baseOffset + start, baseOffset + end),
                    VJavaSyntaxHighlighter.MARKUP_TAG, holder);
            return;
        }
        int eq = inner.indexOf('=', start);
        if (eq > start && eq < end) {
            // "{tag=" part
            applyKey(TextRange.create(baseOffset + start, baseOffset + eq + 1),
                    VJavaSyntaxHighlighter.MARKUP_TAG, holder);
            int argStart = eq + 1;
            int argEnd = Math.max(argStart, end - 1);
            if (argEnd > argStart) {
                TextAttributesKey valKey = HEX_COLOR.matcher(argument.trim()).matches()
                        ? VJavaSyntaxHighlighter.HEX_COLOR
                        : VJavaSyntaxHighlighter.MARKUP_ATTRIBUTE;
                applyKey(TextRange.create(baseOffset + argStart, baseOffset + argEnd), valKey, holder);
            }
            // closing "}"
            applyKey(TextRange.create(baseOffset + end - 1, baseOffset + end),
                    VJavaSyntaxHighlighter.MARKUP_TAG, holder);
        } else {
            applyKey(TextRange.create(baseOffset + start, baseOffset + end),
                    VJavaSyntaxHighlighter.MARKUP_TAG, holder);
        }
    }

    private static void annotateBackslashEscapes(@NotNull String inner,
                                                 int baseOffset,
                                                 @NotNull AnnotationHolder holder) {
        Matcher m = ANY_BACKSLASH.matcher(inner);
        while (m.find()) {
            int start = m.start();
            Matcher valid = VALID_BACKSLASH.matcher(inner).region(start, inner.length());
            if (valid.lookingAt()) {
                applyKey(TextRange.create(baseOffset + start, baseOffset + valid.end()),
                        VJavaSyntaxHighlighter.STRING_ESCAPE, holder);
            } else {
                applyKey(TextRange.create(baseOffset + start, baseOffset + m.end()),
                        VJavaSyntaxHighlighter.INVALID_STRING_ESCAPE, holder);
            }
        }
    }

    private static boolean isDisplayTextString(@NotNull PsiElement stringLiteral) {
        PsiElement parent = stringLiteral.getParent();
        if (parent == null || parent.getNode() == null) {
            return false;
        }
        IElementType pt = parent.getNode().getElementType();
        if (pt == VJavaElementTypes.DIALOGUE_STATEMENT
                || pt == VJavaElementTypes.MENU
                || pt == VJavaElementTypes.MENU_CHOICE) {
            return true;
        }
        if (pt == VJavaElementTypes.WIDGET_STATEMENT) {
            PsiElement head = parent.getFirstChild();
            if (head == null || !UI_TEXT_WIDGETS.contains(head.getText())) {
                return false;
            }
            // Only the first positional text argument of text/textbutton/label, not action "..."
            PsiElement prev = stringLiteral.getPrevSibling();
            while (prev != null && prev.getNode() != null
                    && prev.getNode().getElementType() == com.intellij.psi.TokenType.WHITE_SPACE) {
                prev = prev.getPrevSibling();
            }
            return prev == head;
        }
        return false;
    }

    private static boolean overlaps(@NotNull List<TextRange> ranges, int start, int end) {
        for (TextRange r : ranges) {
            if (start < r.getEndOffset() && end > r.getStartOffset()) {
                return true;
            }
        }
        return false;
    }

    private static int findMatchingBrace(@NotNull String s, int openOffset) {
        int depth = 0;
        for (int i = openOffset; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    private static void applyKey(@NotNull TextRange range,
                                 @NotNull TextAttributesKey key,
                                 @NotNull AnnotationHolder holder) {
        if (!range.isEmpty()) {
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                    .range(range)
                    .textAttributes(key)
                    .create();
        }
    }
}
