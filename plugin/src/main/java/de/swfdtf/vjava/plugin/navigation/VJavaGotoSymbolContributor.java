package de.swfdtf.vjava.plugin.navigation;

import com.intellij.navigation.ChooseByNameContributorEx;
import com.intellij.navigation.NavigationItem;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.stubs.StubIndex;
import com.intellij.util.Processor;
import com.intellij.util.indexing.FindSymbolParameters;
import com.intellij.util.indexing.IdFilter;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import de.swfdtf.vjava.plugin.stubs.VJavaDeclarationIndex;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Go to Symbol over the stub index ({@code #5282}): labels, functions, types, screens and definitions, without
 * parsing any file.
 */
public final class VJavaGotoSymbolContributor implements ChooseByNameContributorEx {

    @Override
    public void processNames(@NotNull Processor<? super String> processor, @NotNull GlobalSearchScope scope,
                             @Nullable IdFilter filter) {
        StubIndex.getInstance().processAllKeys(VJavaDeclarationIndex.KEY, processor, scope, filter);
    }

    @Override
    public void processElementsWithName(@NotNull String name, @NotNull Processor<? super NavigationItem> processor,
                                        @NotNull FindSymbolParameters parameters) {
        StubIndex.getInstance().processElements(VJavaDeclarationIndex.KEY, name, parameters.getProject(),
                parameters.getSearchScope(), parameters.getIdFilter(), VJavaNamedDeclaration.class, processor::process);
    }
}
