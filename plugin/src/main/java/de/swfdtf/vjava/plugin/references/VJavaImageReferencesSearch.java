package de.swfdtf.vjava.plugin.references;

import com.intellij.openapi.application.QueryExecutorBase;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiReference;
import com.intellij.psi.search.PsiSearchScopeUtil;
import com.intellij.psi.search.searches.ReferencesSearch;
import com.intellij.util.Processor;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;

/**
 * Find Usages of {@code image <tag> <attributes>}: the usages name the tag only, so the word search for the full
 * declaration name cannot find them.
 */
public final class VJavaImageReferencesSearch
        extends QueryExecutorBase<PsiReference, ReferencesSearch.SearchParameters> {

    /** Runs inside a read action. */
    public VJavaImageReferencesSearch() {
        super(true);
    }

    @Override
    public void processQuery(@NotNull ReferencesSearch.SearchParameters parameters,
                             @NotNull Processor<? super PsiReference> consumer) {
        PsiElement target = parameters.getElementToSearch();
        if (!(target instanceof VJavaNamedDeclaration declaration) || !declaration.getKind().equals("image")
                || declaration.getNameIdentifier() == null) {
            return;
        }
        String tag = declaration.getNameIdentifier().getText();
        if (tag.equals(declaration.getName())) {
            return; // a one-word image is found by the platform's word search
        }
        for (PsiFile file : VJavaFiles.all(parameters.getProject())) {
            if (!PsiSearchScopeUtil.isInScope(parameters.getEffectiveSearchScope(), file)) {
                continue;
            }
            for (VJavaPluginSymbols.Symbol ref : VJavaFiles.symbols(file).references()) {
                if (!ref.name().equals(tag)) {
                    continue;
                }
                PsiReference reference = file.findReferenceAt(ref.start());
                if (reference != null && reference.isReferenceTo(target) && !consumer.process(reference)) {
                    return;
                }
            }
        }
    }
}
