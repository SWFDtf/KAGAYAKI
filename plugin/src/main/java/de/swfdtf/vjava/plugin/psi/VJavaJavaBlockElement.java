package de.swfdtf.vjava.plugin.psi;

import com.intellij.lang.ASTNode;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.LiteralTextEscaper;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.PsiLanguageInjectionHost;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.lang.VJavaLanguage;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Composite PSI element for {@code @->{ … }<<} embedded Java blocks, acting as a
 * {@link PsiLanguageInjectionHost} so IntelliJ injects Java 21 with 1:1 offset mapping.
 */
public class VJavaJavaBlockElement extends VJavaPsiElement implements PsiLanguageInjectionHost {

    public VJavaJavaBlockElement(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public boolean isValidHost() {
        return getInnerRange() != null;
    }

    /**
     * Returns the {@link TextRange} (relative to this host element) covering the Java code between
     * {@code @->{} and {@code }<<}, or {@code null} if the block has no opening delimiter.
     */
    public @Nullable TextRange getInnerRange() {
        ASTNode startNode = getNode().findChildByType(VJavaTokenTypes.JAVA_BLOCK_START);
        int start;
        if (startNode != null) {
            start = startNode.getStartOffsetInParent() + startNode.getTextLength();
        } else {
            ASTNode docNode = getNode().findChildByType(VJavaTokenTypes.DOC_PREFIX);
            if (docNode == null) {
                return null;
            }
            String docText = docNode.getText();
            int marker = docText.indexOf("@->{");
            if (marker < 0) {
                return null;
            }
            start = docNode.getStartOffsetInParent() + marker + 4;
        }
        ASTNode endNode = getNode().findChildByType(VJavaTokenTypes.JAVA_BLOCK_END);
        int end = endNode != null ? endNode.getStartOffsetInParent() : getTextLength();
        if (end < start) {
            return null;
        }
        return TextRange.create(start, end);
    }

    @Override
    public PsiLanguageInjectionHost updateText(@NotNull String text) {
        TextRange inner = getInnerRange();
        if (inner == null) {
            return this;
        }
        String current = getText();
        String updated = current.substring(0, inner.getStartOffset())
                + text
                + current.substring(inner.getEndOffset());
        PsiFile dummy = PsiFileFactory.getInstance(getProject())
                .createFileFromText("dummy.vjava", VJavaLanguage.INSTANCE, updated);
        VJavaJavaBlockElement replacement = PsiTreeUtil.findChildOfType(dummy, VJavaJavaBlockElement.class);
        if (replacement == null) {
            return this;
        }
        return (PsiLanguageInjectionHost) replace(replacement);
    }

    @Override
    public @NotNull LiteralTextEscaper<? extends PsiLanguageInjectionHost> createLiteralTextEscaper() {
        return LiteralTextEscaper.createSimple(this);
    }
}
