package de.swfdtf.vjava.plugin.psi;

import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import org.jetbrains.annotations.NotNull;

/**
 * Generic composite PSI element of the vJava tree (statements, blocks, expressions).
 */
public class VJavaPsiElement extends ASTWrapperPsiElement {

    public VJavaPsiElement(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public String toString() {
        return "VJavaPsiElement(" + getNode().getElementType() + ")";
    }
}
