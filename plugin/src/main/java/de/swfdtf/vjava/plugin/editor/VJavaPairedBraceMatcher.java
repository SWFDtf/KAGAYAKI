package de.swfdtf.vjava.plugin.editor;

import com.intellij.lang.BracePair;
import com.intellij.lang.PairedBraceMatcher;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Brace matching for parentheses, brackets, and braces in {@code .vjava} files.
 */
public final class VJavaPairedBraceMatcher implements PairedBraceMatcher {

    private static final BracePair[] PAIRS = {
        new BracePair(VJavaTokenTypes.LPAREN, VJavaTokenTypes.RPAREN, false),
        new BracePair(VJavaTokenTypes.LBRACKET, VJavaTokenTypes.RBRACKET, false),
        new BracePair(VJavaTokenTypes.LBRACE, VJavaTokenTypes.RBRACE, true),
        new BracePair(VJavaTokenTypes.JAVA_BLOCK_START, VJavaTokenTypes.JAVA_BLOCK_END, true),
    };

    @Override
    public BracePair @NotNull [] getPairs() {
        return PAIRS;
    }

    @Override
    public boolean isPairedBracesAllowedBeforeType(@NotNull IElementType lbraceType, @Nullable IElementType contextType) {
        return true;
    }

    @Override
    public int getCodeConstructStart(PsiFile file, int openingBraceOffset) {
        return openingBraceOffset;
    }
}
