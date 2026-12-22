package de.swfdtf.vjava.plugin.psi;

import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiReference;
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry;
import org.jetbrains.annotations.NotNull;

/**
 * Generic composite PSI element of the vJava tree (statements, blocks, expressions).
 */
public class VJavaPsiElement extends ASTWrapperPsiElement {

    public VJavaPsiElement(@NotNull ASTNode node) {
        super(node);
    }

    @Override
    public PsiReference @NotNull [] getReferences() {
        return ReferenceProvidersRegistry.getReferencesFromProviders(this);
    }

    @Override
    public PsiReference getReference() {
        PsiReference[] references = getReferences();
        return references.length == 0 ? null : references[0];
    }

    @Override
    public String toString() {
        return "VJavaPsiElement(" + getNode().getElementType() + ")";
    }
}
