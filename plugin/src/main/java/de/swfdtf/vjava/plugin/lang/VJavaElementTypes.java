package de.swfdtf.vjava.plugin.lang;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;

/**
 * Composite element types produced by {@link de.swfdtf.vjava.plugin.parser.VJavaPsiParser}. The stub-based
 * declaration types (label, screen, define, ...) live in {@link VJavaStubTypes}.
 */
public interface VJavaElementTypes {

    /** Indented statement list below a block header (the line ending in a colon). */
    IElementType BLOCK = new VJavaElementType("BLOCK");
    /** Expression or condition (all tokens up to the block colon, the arrow or the end of the line). */
    IElementType EXPRESSION = new VJavaElementType("EXPRESSION");
    /** A quoted string, merged from the lexer's quote/content/quote tokens. */
    IElementType STRING_LITERAL = new VJavaElementType("STRING_LITERAL");
    /** {@code [speaker] "text" [with transition]}. */
    IElementType DIALOGUE_STATEMENT = new VJavaElementType("DIALOGUE_STATEMENT");
    /** {@code $ name = expression}. */
    IElementType ASSIGNMENT_STATEMENT = new VJavaElementType("ASSIGNMENT_STATEMENT");
    /** {@code jump label}. */
    IElementType JUMP_STATEMENT = new VJavaElementType("JUMP_STATEMENT");
    /** {@code call label}. */
    IElementType CALL_STATEMENT = new VJavaElementType("CALL_STATEMENT");
    /** {@code return [expression]}. */
    IElementType RETURN_STATEMENT = new VJavaElementType("RETURN_STATEMENT");
    /** {@code if} chain: one {@link #IF_BRANCH} followed by any number of elif/else branches. */
    IElementType IF_STATEMENT = new VJavaElementType("IF_STATEMENT");
    /** {@code if condition:} with its block. */
    IElementType IF_BRANCH = new VJavaElementType("IF_BRANCH");
    /** {@code elif condition:} with its block. */
    IElementType ELIF_BRANCH = new VJavaElementType("ELIF_BRANCH");
    /** {@code else:} with its block. */
    IElementType ELSE_BRANCH = new VJavaElementType("ELSE_BRANCH");
    /** {@code while condition:} with its block. */
    IElementType WHILE_STATEMENT = new VJavaElementType("WHILE_STATEMENT");
    /** {@code menu ["caption"]:} with its choices. */
    IElementType MENU = new VJavaElementType("MENU");
    /** {@code timeout seconds -> target} inside a menu. */
    IElementType MENU_TIMEOUT = new VJavaElementType("MENU_TIMEOUT");
    /** One menu choice: {@code "text" [if cond] [disabled [if cond]] (-> [jump] label | : block)}. */
    IElementType MENU_CHOICE = new VJavaElementType("MENU_CHOICE");
    /** {@code [:: doc] @->{ java }<<}. */
    IElementType JAVA_BLOCK = new VJavaElementType("JAVA_BLOCK");
    /** Widget statement inside a {@code screen}. */
    IElementType WIDGET_STATEMENT = new VJavaElementType("WIDGET_STATEMENT");
    /** Any other keyword- or identifier-led statement ({@code scene}, {@code show}, {@code play}, ATL, ...). */
    IElementType COMMAND_STATEMENT = new VJavaElementType("COMMAND_STATEMENT");
    /** A line that starts with a token which cannot start a statement. */
    IElementType UNKNOWN_STATEMENT = new VJavaElementType("UNKNOWN_STATEMENT");

    /** All statement kinds (used by structure checks). */
    TokenSet STATEMENTS = TokenSet.create(DIALOGUE_STATEMENT, ASSIGNMENT_STATEMENT, JUMP_STATEMENT, CALL_STATEMENT,
            RETURN_STATEMENT, IF_STATEMENT, WHILE_STATEMENT, MENU, JAVA_BLOCK, WIDGET_STATEMENT, COMMAND_STATEMENT,
            UNKNOWN_STATEMENT);
}
