package de.swfdtf.vjava.plugin.lang;

import com.intellij.lang.ASTNode;
import com.intellij.lang.ParserDefinition;
import com.intellij.lang.PsiParser;
import com.intellij.lexer.Lexer;
import com.intellij.openapi.project.Project;
import com.intellij.psi.FileViewProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.IFileElementType;
import com.intellij.psi.tree.TokenSet;
import de.swfdtf.vjava.plugin.parser.VJavaPsiParser;
import de.swfdtf.vjava.plugin.psi.VJavaJavaBlockElement;
import de.swfdtf.vjava.plugin.psi.VJavaPsiElement;
import de.swfdtf.vjava.plugin.stubs.VJavaNamedStubType;
import org.jetbrains.annotations.NotNull;

/**
 * {@link ParserDefinition} of vJava: full PSI tree ({@link VJavaPsiParser}) with stub-based declarations
 * ({@link VJavaStubTypes}) that are indexed by {@link de.swfdtf.vjava.plugin.stubs.VJavaDeclarationIndex}.
 */
public class VJavaParserDefinition implements ParserDefinition {

    public static final IFileElementType FILE = new VJavaFileElementType();

    public static final TokenSet WHITESPACE = TokenSet.create(TokenType.WHITE_SPACE);
    public static final TokenSet COMMENTS   = TokenSet.create(VJavaTokenTypes.LINE_COMMENT, VJavaTokenTypes.DOC_COMMENT);
    public static final TokenSet STRINGS    = TokenSet.create(VJavaTokenTypes.STRING);

    @Override
    public @NotNull Lexer createLexer(Project project) {
        return new VJavaLexer();
    }

    @Override
    public @NotNull PsiParser createParser(Project project) {
        return new VJavaPsiParser();
    }

    @Override
    public @NotNull IFileElementType getFileNodeType() {
        return FILE;
    }

    @Override
    public @NotNull TokenSet getWhitespaceTokens() {
        return WHITESPACE;
    }

    @Override
    public @NotNull TokenSet getCommentTokens() {
        return COMMENTS;
    }

    @Override
    public @NotNull TokenSet getStringLiteralElements() {
        return STRINGS;
    }

    @Override
    public @NotNull PsiElement createElement(ASTNode node) {
        IElementType type = node.getElementType();
        if (type instanceof VJavaNamedStubType stubType) {
            return stubType.createPsi(node);
        }
        if (type == VJavaElementTypes.JAVA_BLOCK) {
            return new VJavaJavaBlockElement(node);
        }
        return new VJavaPsiElement(node);
    }

    @Override
    public @NotNull PsiFile createFile(@NotNull FileViewProvider viewProvider) {
        return new VJavaPsiFile(viewProvider);
    }
}
