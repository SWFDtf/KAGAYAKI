package de.swfdtf.vjava.plugin.psi;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.FileTypeIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.lsp.VJavaPluginSymbols;
import de.swfdtf.vjava.plugin.lang.VJavaFileType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Project-wide access to vJava files and their symbols.
 */
public final class VJavaFiles {

    private VJavaFiles() {
    }

    /** @return all vJava files of the project, sorted by path */
    public static List<PsiFile> all(@NotNull Project project) {
        List<VirtualFile> files = new ArrayList<>(
                FileTypeIndex.getFiles(VJavaFileType.INSTANCE, GlobalSearchScope.projectScope(project)));
        files.sort(Comparator.comparing(VirtualFile::getPath));
        PsiManager manager = PsiManager.getInstance(project);
        List<PsiFile> result = new ArrayList<>(files.size());
        for (VirtualFile file : files) {
            PsiFile psi = manager.findFile(file);
            if (psi != null) {
                result.add(psi);
            }
        }
        return result;
    }

    /** @return the LSP symbols of a file, cached until the file changes */
    public static @NotNull VJavaPluginSymbols.Symbols symbols(@NotNull PsiFile file) {
        return CachedValuesManager.getCachedValue(file, () -> CachedValueProvider.Result.create(
                VJavaPluginSymbols.scan(file.getViewProvider().getContents().toString()), file));
    }

    /**
     * @return the declaration named by the token at {@code offset}, the token itself if there is no declaration
     *         element for it, or {@code null}
     */
    public static PsiElement declarationAt(@NotNull PsiFile file, int offset) {
        PsiElement leaf = file.findElementAt(offset);
        if (leaf == null) {
            return null;
        }
        VJavaNamedDeclaration declaration = PsiTreeUtil.getParentOfType(leaf, VJavaNamedDeclaration.class);
        return declaration != null && declaration.getNameIdentifier() == leaf ? declaration : leaf;
    }
}
