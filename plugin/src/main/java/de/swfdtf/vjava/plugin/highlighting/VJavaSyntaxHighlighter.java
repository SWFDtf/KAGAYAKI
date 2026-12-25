package de.swfdtf.vjava.plugin.highlighting;

import com.intellij.lexer.Lexer;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.HighlighterColors;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase;
import com.intellij.psi.tree.IElementType;
import de.swfdtf.vjava.plugin.lang.VJavaLexer;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;

import static com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey;

/**
 * Maps VJava lexer token types to {@link TextAttributesKey} colour slots and declares
 * fine-grained semantic and inline-markup attribute keys used by {@code VJavaSemanticAnnotator},
 * {@code VJavaStringAnnotator}, and {@link VJavaColorSettingsPage}.
 */
public class VJavaSyntaxHighlighter extends SyntaxHighlighterBase {

    // ------------------------------------------------------------------ //
    //  Comments & Doc Comments                                             //
    // ------------------------------------------------------------------ //

    public static final TextAttributesKey COMMENT =
        createTextAttributesKey("VJAVA_LINE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT);

    public static final TextAttributesKey DOC_COMMENT =
        createTextAttributesKey("VJAVA_DOC_COMMENT", DefaultLanguageHighlighterColors.DOC_COMMENT);

    public static final TextAttributesKey DOC_COMMENT_TAG =
        createTextAttributesKey("VJAVA_DOC_COMMENT_TAG", DefaultLanguageHighlighterColors.DOC_COMMENT_TAG);

    public static final TextAttributesKey DOC_COMMENT_LINK =
        createTextAttributesKey("VJAVA_DOC_COMMENT_LINK", DefaultLanguageHighlighterColors.DOC_COMMENT_TAG_VALUE);

    // ------------------------------------------------------------------ //
    //  Strings, Escapes & Rich-Text Sub-Highlighting                       //
    // ------------------------------------------------------------------ //

    public static final TextAttributesKey STRING =
        createTextAttributesKey("VJAVA_STRING", DefaultLanguageHighlighterColors.STRING);

    public static final TextAttributesKey STRING_PREFIX =
        createTextAttributesKey("VJAVA_STRING_PREFIX", DefaultLanguageHighlighterColors.KEYWORD);

    public static final TextAttributesKey STRING_ESCAPE =
        createTextAttributesKey("VJAVA_STRING_ESCAPE", DefaultLanguageHighlighterColors.VALID_STRING_ESCAPE);

    public static final TextAttributesKey INVALID_STRING_ESCAPE =
        createTextAttributesKey("VJAVA_INVALID_STRING_ESCAPE",
            DefaultLanguageHighlighterColors.INVALID_STRING_ESCAPE);

    /** Used by VJavaStringAnnotator for [var] / [expr] interpolation inside strings */
    public static final TextAttributesKey INTERPOLATION =
        createTextAttributesKey("VJAVA_INTERPOLATION", DefaultLanguageHighlighterColors.INSTANCE_FIELD);

    /** Used by VJavaStringAnnotator for {b}, {color=#...} markup tags inside strings */
    public static final TextAttributesKey MARKUP_TAG =
        createTextAttributesKey("VJAVA_MARKUP_TAG", DefaultLanguageHighlighterColors.MARKUP_TAG);

    /** Used by VJavaStringAnnotator for argument values inside {tag=arg} */
    public static final TextAttributesKey MARKUP_ATTRIBUTE =
        createTextAttributesKey("VJAVA_MARKUP_ATTRIBUTE", DefaultLanguageHighlighterColors.MARKUP_ATTRIBUTE);

    /** Used by VJavaStringAnnotator for [beat Nms], [breath], [overlap], [cut] */
    public static final TextAttributesKey DIALOGUE_BEAT =
        createTextAttributesKey("VJAVA_DIALOGUE_BEAT", DefaultLanguageHighlighterColors.METADATA);

    /** Used by VJavaStringAnnotator for [[codex:id|Text]] and [[ev:id]] */
    public static final TextAttributesKey CODEX_LINK =
        createTextAttributesKey("VJAVA_CODEX_LINK", DefaultLanguageHighlighterColors.DOC_COMMENT_MARKUP);

    /** Used by VJavaStringAnnotator for ICU {n, plural, one {#}} keywords */
    public static final TextAttributesKey ICU_KEYWORD =
        createTextAttributesKey("VJAVA_ICU_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD);

    /** Used by VJavaStringAnnotator for #RGB / #RRGGBB / #RRGGBBAA color values */
    public static final TextAttributesKey HEX_COLOR =
        createTextAttributesKey("VJAVA_HEX_COLOR", DefaultLanguageHighlighterColors.NUMBER);

    // ------------------------------------------------------------------ //
    //  Numbers, Keywords, Types & Predefined Symbols                       //
    // ------------------------------------------------------------------ //

    public static final TextAttributesKey NUMBER =
        createTextAttributesKey("VJAVA_NUMBER", DefaultLanguageHighlighterColors.NUMBER);

    public static final TextAttributesKey KEYWORD =
        createTextAttributesKey("VJAVA_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD);

    public static final TextAttributesKey BUILTIN_TYPE =
        createTextAttributesKey("VJAVA_BUILTIN_TYPE", DefaultLanguageHighlighterColors.KEYWORD);

    public static final TextAttributesKey TYPE_NAME =
        createTextAttributesKey("VJAVA_TYPE_NAME", DefaultLanguageHighlighterColors.CLASS_NAME);

    public static final TextAttributesKey PREDEFINED =
        createTextAttributesKey("VJAVA_PREDEFINED", DefaultLanguageHighlighterColors.PREDEFINED_SYMBOL);

    public static final TextAttributesKey ANNOTATION =
        createTextAttributesKey("VJAVA_ANNOTATION", DefaultLanguageHighlighterColors.METADATA);

    // ------------------------------------------------------------------ //
    //  Semantic Declarations & References (VJavaSemanticAnnotator)         //
    // ------------------------------------------------------------------ //

    public static final TextAttributesKey LABEL_DECLARATION =
        createTextAttributesKey("VJAVA_LABEL_DECLARATION", DefaultLanguageHighlighterColors.FUNCTION_DECLARATION);

    public static final TextAttributesKey LABEL_REFERENCE =
        createTextAttributesKey("VJAVA_LABEL_REFERENCE", DefaultLanguageHighlighterColors.FUNCTION_CALL);

    public static final TextAttributesKey CHARACTER_SPEAKER =
        createTextAttributesKey("VJAVA_CHARACTER_SPEAKER", DefaultLanguageHighlighterColors.STATIC_FIELD);

    public static final TextAttributesKey IMAGE_TAG =
        createTextAttributesKey("VJAVA_IMAGE_TAG", DefaultLanguageHighlighterColors.CONSTANT);

    public static final TextAttributesKey SPRITE_ATTRIBUTE =
        createTextAttributesKey("VJAVA_SPRITE_ATTRIBUTE", DefaultLanguageHighlighterColors.INSTANCE_FIELD);

    public static final TextAttributesKey SCREEN_NAME =
        createTextAttributesKey("VJAVA_SCREEN_NAME", DefaultLanguageHighlighterColors.CLASS_NAME);

    public static final TextAttributesKey TRANSFORM_NAME =
        createTextAttributesKey("VJAVA_TRANSFORM_NAME", DefaultLanguageHighlighterColors.INTERFACE_NAME);

    public static final TextAttributesKey FUNCTION_DECLARATION =
        createTextAttributesKey("VJAVA_FUNCTION_DECLARATION", DefaultLanguageHighlighterColors.FUNCTION_DECLARATION);

    public static final TextAttributesKey FUNCTION_CALL =
        createTextAttributesKey("VJAVA_FUNCTION_CALL", DefaultLanguageHighlighterColors.FUNCTION_CALL);

    public static final TextAttributesKey PARAMETER =
        createTextAttributesKey("VJAVA_PARAMETER", DefaultLanguageHighlighterColors.PARAMETER);

    public static final TextAttributesKey CONSTANT =
        createTextAttributesKey("VJAVA_CONSTANT", DefaultLanguageHighlighterColors.CONSTANT);

    public static final TextAttributesKey MUTABLE_VARIABLE =
        createTextAttributesKey("VJAVA_MUTABLE_VARIABLE", DefaultLanguageHighlighterColors.LOCAL_VARIABLE);

    public static final TextAttributesKey PROPERTY_KEY =
        createTextAttributesKey("VJAVA_PROPERTY_KEY", DefaultLanguageHighlighterColors.INSTANCE_FIELD);

    public static final TextAttributesKey DEPRECATED_SYMBOL =
        createTextAttributesKey("VJAVA_DEPRECATED_SYMBOL",
            com.intellij.openapi.editor.colors.CodeInsightColors.DEPRECATED_ATTRIBUTES);

    // ------------------------------------------------------------------ //
    //  Operators, Punctuation & Identifiers                                //
    // ------------------------------------------------------------------ //

    public static final TextAttributesKey OPERATION_SIGN =
        createTextAttributesKey("VJAVA_OPERATION_SIGN", DefaultLanguageHighlighterColors.OPERATION_SIGN);

    public static final TextAttributesKey DOLLAR =
        createTextAttributesKey("VJAVA_DOLLAR", DefaultLanguageHighlighterColors.KEYWORD);

    public static final TextAttributesKey ARROW =
        createTextAttributesKey("VJAVA_ARROW", DefaultLanguageHighlighterColors.OPERATION_SIGN);

    public static final TextAttributesKey COLON =
        createTextAttributesKey("VJAVA_COLON", DefaultLanguageHighlighterColors.OPERATION_SIGN);

    public static final TextAttributesKey PARENTHESES =
        createTextAttributesKey("VJAVA_PARENTHESES", DefaultLanguageHighlighterColors.PARENTHESES);

    public static final TextAttributesKey BRACKETS =
        createTextAttributesKey("VJAVA_BRACKETS", DefaultLanguageHighlighterColors.BRACKETS);

    public static final TextAttributesKey BRACES =
        createTextAttributesKey("VJAVA_BRACES", DefaultLanguageHighlighterColors.BRACES);

    public static final TextAttributesKey COMMA =
        createTextAttributesKey("VJAVA_COMMA", DefaultLanguageHighlighterColors.COMMA);

    public static final TextAttributesKey DOT =
        createTextAttributesKey("VJAVA_DOT", DefaultLanguageHighlighterColors.DOT);

    public static final TextAttributesKey SEMICOLON =
        createTextAttributesKey("VJAVA_SEMICOLON", DefaultLanguageHighlighterColors.SEMICOLON);

    public static final TextAttributesKey IDENTIFIER =
        createTextAttributesKey("VJAVA_IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER);

    // ------------------------------------------------------------------ //
    //  Embedded Java 21 Blocks                                             //
    // ------------------------------------------------------------------ //

    public static final TextAttributesKey JAVA_BLOCK_DELIMITER =
        createTextAttributesKey("VJAVA_JAVA_BLOCK_DELIMITER", DefaultLanguageHighlighterColors.TEMPLATE_LANGUAGE_COLOR);

    public static final TextAttributesKey JAVA_BLOCK_CONTENT =
        createTextAttributesKey("VJAVA_JAVA_BLOCK_CONTENT", DefaultLanguageHighlighterColors.TEMPLATE_LANGUAGE_COLOR);

    public static final TextAttributesKey DOC_PREFIX =
        createTextAttributesKey("VJAVA_DOC_PREFIX", DefaultLanguageHighlighterColors.DOC_COMMENT);

    public static final TextAttributesKey BAD_CHARACTER =
        createTextAttributesKey("VJAVA_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER);

    // ------------------------------------------------------------------ //
    //  SyntaxHighlighterBase implementation                               //
    // ------------------------------------------------------------------ //

    private static final TextAttributesKey[] COMMENT_KEYS       = { COMMENT };
    private static final TextAttributesKey[] DOC_COMMENT_KEYS   = { DOC_COMMENT };
    private static final TextAttributesKey[] STRING_KEYS        = { STRING };
    private static final TextAttributesKey[] STRING_PREFIX_KEYS = { STRING_PREFIX };
    private static final TextAttributesKey[] NUMBER_KEYS        = { NUMBER };
    private static final TextAttributesKey[] KEYWORD_KEYS       = { KEYWORD };
    private static final TextAttributesKey[] BUILTIN_TYPE_KEYS  = { BUILTIN_TYPE };
    private static final TextAttributesKey[] ANNOTATION_KEYS    = { ANNOTATION };
    private static final TextAttributesKey[] PREDEFINED_KEYS    = { PREDEFINED };
    private static final TextAttributesKey[] OP_KEYS            = { OPERATION_SIGN };
    private static final TextAttributesKey[] DOLLAR_KEYS        = { DOLLAR };
    private static final TextAttributesKey[] ARROW_KEYS         = { ARROW };
    private static final TextAttributesKey[] COLON_KEYS         = { COLON };
    private static final TextAttributesKey[] PAREN_KEYS         = { PARENTHESES };
    private static final TextAttributesKey[] BRACKET_KEYS       = { BRACKETS };
    private static final TextAttributesKey[] BRACE_KEYS         = { BRACES };
    private static final TextAttributesKey[] COMMA_KEYS         = { COMMA };
    private static final TextAttributesKey[] DOT_KEYS           = { DOT };
    private static final TextAttributesKey[] SEMICOLON_KEYS     = { SEMICOLON };
    private static final TextAttributesKey[] IDENTIFIER_KEYS    = { IDENTIFIER };
    private static final TextAttributesKey[] JAVA_DELIM_KEYS    = { JAVA_BLOCK_DELIMITER };
    private static final TextAttributesKey[] JAVA_CONTENT_KEYS  = { JAVA_BLOCK_CONTENT };
    private static final TextAttributesKey[] DOC_PREFIX_KEYS    = { DOC_PREFIX };
    private static final TextAttributesKey[] BAD_CHAR_KEYS      = { BAD_CHARACTER };
    private static final TextAttributesKey[] EMPTY_KEYS         = {};

    @Override
    public @NotNull Lexer getHighlightingLexer() {
        return new VJavaLexer();
    }

    @Override
    public TextAttributesKey @NotNull [] getTokenHighlights(IElementType tokenType) {
        if (tokenType == VJavaTokenTypes.LINE_COMMENT)       return COMMENT_KEYS;
        if (tokenType == VJavaTokenTypes.DOC_COMMENT)        return DOC_COMMENT_KEYS;
        if (tokenType == VJavaTokenTypes.STRING)             return STRING_KEYS;
        if (tokenType == VJavaTokenTypes.STRING_PREFIX)      return STRING_PREFIX_KEYS;
        if (tokenType == VJavaTokenTypes.NUMBER)             return NUMBER_KEYS;
        if (tokenType == VJavaTokenTypes.KEYWORD)            return KEYWORD_KEYS;
        if (tokenType == VJavaTokenTypes.BUILTIN_TYPE)       return BUILTIN_TYPE_KEYS;
        if (tokenType == VJavaTokenTypes.ANNOTATION)         return ANNOTATION_KEYS;
        if (tokenType == VJavaTokenTypes.PREDEFINED)         return PREDEFINED_KEYS;
        if (tokenType == VJavaTokenTypes.OPERATION_SIGN)     return OP_KEYS;
        if (tokenType == VJavaTokenTypes.DOLLAR)             return DOLLAR_KEYS;
        if (tokenType == VJavaTokenTypes.ARROW)              return ARROW_KEYS;
        if (tokenType == VJavaTokenTypes.COLON)              return COLON_KEYS;
        if (tokenType == VJavaTokenTypes.LPAREN
         || tokenType == VJavaTokenTypes.RPAREN)             return PAREN_KEYS;
        if (tokenType == VJavaTokenTypes.LBRACKET
         || tokenType == VJavaTokenTypes.RBRACKET)           return BRACKET_KEYS;
        if (tokenType == VJavaTokenTypes.LBRACE
         || tokenType == VJavaTokenTypes.RBRACE)             return BRACE_KEYS;
        if (tokenType == VJavaTokenTypes.COMMA)              return COMMA_KEYS;
        if (tokenType == VJavaTokenTypes.DOT)                return DOT_KEYS;
        if (tokenType == VJavaTokenTypes.SEMICOLON)          return SEMICOLON_KEYS;
        if (tokenType == VJavaTokenTypes.IDENTIFIER)         return IDENTIFIER_KEYS;
        if (tokenType == VJavaTokenTypes.JAVA_BLOCK_START
         || tokenType == VJavaTokenTypes.JAVA_BLOCK_END)     return JAVA_DELIM_KEYS;
        if (tokenType == VJavaTokenTypes.JAVA_BLOCK_CONTENT) return JAVA_CONTENT_KEYS;
        if (tokenType == VJavaTokenTypes.DOC_PREFIX)         return DOC_PREFIX_KEYS;
        if (tokenType == VJavaTokenTypes.BAD_CHARACTER)      return BAD_CHAR_KEYS;
        return EMPTY_KEYS;
    }
}
