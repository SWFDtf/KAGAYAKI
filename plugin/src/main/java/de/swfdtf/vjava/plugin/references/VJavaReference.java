package de.swfdtf.vjava.plugin.references;

import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementResolveResult;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiPolyVariantReferenceBase;
import com.intellij.psi.ResolveResult;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Reference to a label, character or image by name ({@code #5281}).
 *
 * <p>References with {@code counted == false} (menu arrows, {@code Jump("...")}, dialogue speakers) only navigate:
 * the language server does not list them, so Find Usages does not either.</p>
 */
public final class VJavaReference extends PsiPolyVariantReferenceBase<PsiElement> {

    private final String name;
    private final Set<String> kinds;
    private final boolean counted;

    VJavaReference(PsiElement element, TextRange range, String name, Set<String> kinds, boolean counted) {
        super(element, range);
        this.name = name;
        this.kinds = kinds;
        this.counted = counted;
    }

    @Override
    public ResolveResult @NotNull [] multiResolve(boolean incompleteCode) {
        List<ResolveResult> result = new ArrayList<>();
        for (PsiFile file : VJavaFiles.all(getElement().getProject())) {
            for (VJavaPluginSymbols.Symbol declaration : VJavaFiles.symbols(file).declarations()) {
                if (declaration.name().equals(name) && kinds.contains(declaration.type())) {
                    PsiElement target = VJavaFiles.declarationAt(file, declaration.start());
                    if (target != null) {
                        result.add(new PsiElementResolveResult(target));
                    }
                }
            }
        }
        return result.toArray(ResolveResult.EMPTY_ARRAY);
    }

    @Override
    public boolean isReferenceTo(@NotNull PsiElement element) {
        if (!counted) {
            return false;
        }
        for (ResolveResult result : multiResolve(false)) {
            if (getElement().getManager().areElementsEquivalent(result.getElement(), element)) {
                return true;
            }
        }
        return false;
    }
}
