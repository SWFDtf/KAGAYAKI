package de.swfdtf.vjava.plugin.lang;

import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;

/**
 * All token types produced by {@link VJavaLexer}.
 *
 * Token names intentionally mirror DefaultLanguageHighlighterColors
 * semantic categories so the highlighter mapping is obvious.
 */
public interface VJavaTokenTypes {

    // ------------------------------------------------------------------ //
    //  Whitespace & Bad Character                                          //
    // ------------------------------------------------------------------ //
    IElementType WHITE_SPACE   = TokenType.WHITE_SPACE;
    IElementType BAD_CHARACTER = TokenType.BAD_CHARACTER;

    // ------------------------------------------------------------------ //
    //  Comments & Documentation                                            //
    // ------------------------------------------------------------------ //
    /** Lines starting with # or // */
    IElementType LINE_COMMENT  = new VJavaTokenType("LINE_COMMENT");
    /** Doc-comment lines starting with /// */
    IElementType DOC_COMMENT   = new VJavaTokenType("DOC_COMMENT");

    // ------------------------------------------------------------------ //
    //  String Literals                                                     //
    // ------------------------------------------------------------------ //
    IElementType STRING        = new VJavaTokenType("STRING");
    /** Raw / quasi-quoted string prefixes: r, path, regex, color */
    IElementType STRING_PREFIX = new VJavaTokenType("STRING_PREFIX");

    // ------------------------------------------------------------------ //
    //  Numeric Literals                                                    //
    // ------------------------------------------------------------------ //
    IElementType NUMBER        = new VJavaTokenType("NUMBER");

    // ------------------------------------------------------------------ //
    //  Keywords & built-in boolean/null literals                          //
    // ------------------------------------------------------------------ //
    IElementType KEYWORD       = new VJavaTokenType("KEYWORD");

    // ------------------------------------------------------------------ //
    //  Built-in types (Int, Float, Bool, List, Result, Option, ...)       //
    // ------------------------------------------------------------------ //
    IElementType BUILTIN_TYPE  = new VJavaTokenType("BUILTIN_TYPE");

    // ------------------------------------------------------------------ //
    //  Annotations (@pure, @derive, @Rigidbody, @media, @figure, ...)     //
    // ------------------------------------------------------------------ //
    IElementType ANNOTATION    = new VJavaTokenType("ANNOTATION");

    // ------------------------------------------------------------------ //
    //  Predefined symbols: transitions, warpers, positions,               //
    //  matrix functions, global objects, built-in constructors            //
    // ------------------------------------------------------------------ //
    IElementType PREDEFINED    = new VJavaTokenType("PREDEFINED");

    // ------------------------------------------------------------------ //
    //  Operators & Punctuation                                             //
    // ------------------------------------------------------------------ //
    IElementType OPERATION_SIGN = new VJavaTokenType("OPERATION_SIGN");

    // ------------------------------------------------------------------ //
    //  Dollar sign used as statement prefix ($)                           //
    // ------------------------------------------------------------------ //
    IElementType DOLLAR        = new VJavaTokenType("DOLLAR");

    // ------------------------------------------------------------------ //
    //  Java-block delimiters  @->{  and  }<<                              //
    // ------------------------------------------------------------------ //
    IElementType JAVA_BLOCK_START   = new VJavaTokenType("JAVA_BLOCK_START");
    IElementType JAVA_BLOCK_END     = new VJavaTokenType("JAVA_BLOCK_END");
    IElementType JAVA_BLOCK_CONTENT = new VJavaTokenType("JAVA_BLOCK_CONTENT");

    // ------------------------------------------------------------------ //
    //  Doc-prefix for java blocks   ::  …  @->{                          //
    // ------------------------------------------------------------------ //
    IElementType DOC_PREFIX    = new VJavaTokenType("DOC_PREFIX");

    // ------------------------------------------------------------------ //
    //  Arrows ->, =>, |>                                                   //
    // ------------------------------------------------------------------ //
    IElementType ARROW         = new VJavaTokenType("ARROW");

    // ------------------------------------------------------------------ //
    //  Colon  :  (block opener)                                            //
    // ------------------------------------------------------------------ //
    IElementType COLON         = new VJavaTokenType("COLON");

    // ------------------------------------------------------------------ //
    //  Plain identifier                                                   //
    // ------------------------------------------------------------------ //
    IElementType IDENTIFIER    = new VJavaTokenType("IDENTIFIER");

    // ------------------------------------------------------------------ //
    //  Parentheses, brackets, braces                                       //
    // ------------------------------------------------------------------ //
    IElementType LPAREN        = new VJavaTokenType("LPAREN");
    IElementType RPAREN        = new VJavaTokenType("RPAREN");
    IElementType LBRACKET      = new VJavaTokenType("LBRACKET");
    IElementType RBRACKET      = new VJavaTokenType("RBRACKET");
    IElementType LBRACE        = new VJavaTokenType("LBRACE");
    IElementType RBRACE        = new VJavaTokenType("RBRACE");

    // ------------------------------------------------------------------ //
    //  Comma, Dot, Semicolon                                               //
    // ------------------------------------------------------------------ //
    IElementType COMMA         = new VJavaTokenType("COMMA");
    IElementType DOT           = new VJavaTokenType("DOT");
    IElementType SEMICOLON     = new VJavaTokenType("SEMICOLON");
}
