package de.swfdtf.vjava.plugin.structure;

import com.intellij.lang.Language;
import com.intellij.psi.PsiElement;
import com.intellij.psi.tree.IElementType;
import com.intellij.ui.breadcrumbs.BreadcrumbsProvider;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaLanguage;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import org.jetbrains.annotations.NotNull;

/**
 * Editor breadcrumbs: enclosing declarations, menus, choices and control blocks ({@code #5285}).
 */
public final class VJavaBreadcrumbsProvider implements BreadcrumbsProvider {

    @Override
    public Language[] getLanguages() {
        return new Language[] {VJavaLanguage.INSTANCE};
    }

    @Override
    public boolean acceptElement(@NotNull PsiElement element) {
        if (element instanceof VJavaNamedDeclaration) {
            return true;
        }
        IElementType type = element.getNode() == null ? null : element.getNode().getElementType();
        return type == VJavaElementTypes.MENU || type == VJavaElementTypes.MENU_CHOICE
                || type == VJavaElementTypes.IF_BRANCH || type == VJavaElementTypes.ELIF_BRANCH
                || type == VJavaElementTypes.ELSE_BRANCH || type == VJavaElementTypes.WHILE_STATEMENT;
    }

    @Override
    public @NotNull String getElementInfo(@NotNull PsiElement element) {
        if (element instanceof VJavaNamedDeclaration declaration) {
            return declaration.getKind() + " " + declaration.getName();
        }
        String line = element.getText().lines().findFirst().orElse("").strip();
        if (line.endsWith(":")) {
            line = line.substring(0, line.length() - 1);
        }
        return line.length() > 30 ? line.substring(0, 29) + "\u2026" : line;
    }
}
