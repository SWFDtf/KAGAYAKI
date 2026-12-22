package de.swfdtf.vjava.plugin.references;

import com.intellij.lang.cacheBuilder.DefaultWordsScanner;
import com.intellij.lang.cacheBuilder.WordsScanner;
import com.intellij.lang.findUsages.FindUsagesProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.TokenSet;
import de.swfdtf.vjava.plugin.lang.VJavaLexer;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Find Usages for named declarations and the word index behind it.
 */
public final class VJavaFindUsagesProvider implements FindUsagesProvider {

    @Override
    public WordsScanner getWordsScanner() {
        return new DefaultWordsScanner(new VJavaLexer(),
                TokenSet.create(VJavaTokenTypes.IDENTIFIER, VJavaTokenTypes.KEYWORD, VJavaTokenTypes.PREDEFINED),
                TokenSet.create(VJavaTokenTypes.LINE_COMMENT), TokenSet.create(VJavaTokenTypes.STRING));
    }

    @Override
    public boolean canFindUsagesFor(@NotNull PsiElement element) {
        return element instanceof VJavaNamedDeclaration;
    }

    @Override
    public @Nullable String getHelpId(@NotNull PsiElement element) {
        return null;
    }

    @Override
    public @NotNull String getType(@NotNull PsiElement element) {
        return element instanceof VJavaNamedDeclaration declaration ? declaration.getKind() : "";
    }

    @Override
    public @NotNull String getDescriptiveName(@NotNull PsiElement element) {
        String name = element instanceof VJavaNamedDeclaration declaration ? declaration.getName() : null;
        return name == null ? "" : name;
    }

    @Override
    public @NotNull String getNodeText(@NotNull PsiElement element, boolean useFullName) {
        return getDescriptiveName(element);
    }
}
