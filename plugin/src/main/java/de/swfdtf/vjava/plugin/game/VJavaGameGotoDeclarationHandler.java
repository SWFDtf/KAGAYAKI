package de.swfdtf.vjava.plugin.game;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import de.swfdtf.vjava.plugin.lang.VJavaFileType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Jumps from a script to the {@code .java} file of an imported class or to its {@code @VJava} method. */
public final class VJavaGameGotoDeclarationHandler implements GotoDeclarationHandler {

    @Override
    public PsiElement @Nullable [] getGotoDeclarationTargets(@Nullable PsiElement element, int offset,
                                                             Editor editor) {
        PsiFile file = element == null ? null : element.getContainingFile();
        if (file == null || file.getFileType() != VJavaFileType.INSTANCE) {
            return null;
        }
        CharSequence text = editor.getDocument().getCharsSequence();
        int start = offset;
        while (start > 0 && isName(text.charAt(start - 1))) {
            start--;
        }
        int end = offset;
        while (end < text.length() && isName(text.charAt(end))) {
            end++;
        }
        if (start == end) {
            return null;
        }
        String word = text.subSequence(start, end).toString();
        String qualifier = qualifier(text, start);
        String imported = qualifier == null ? VJavaGameClasses.imports(file).get(word)
                : VJavaGameClasses.classOf(file, qualifier);
        boolean member = qualifier != null && imported != null;
        if (imported == null) {
            // "pkg.Name" in the import line: the part before the dot is a package, not a variable.
            imported = VJavaGameClasses.imports(file).get(word);
        }
        VirtualFile java = imported == null ? null : VJavaGameClasses.javaFile(file, imported);
        PsiFile target = java == null ? null : PsiManager.getInstance(file.getProject()).findFile(java);
        if (target == null) {
            return null;
        }
        if (!member) {
            return new PsiElement[] {target};
        }
        for (VJavaGameClasses.Method method : VJavaGameClasses.methods(target.getViewProvider().getContents())) {
            if (method.name().equals(word)) {
                PsiElement name = target.findElementAt(method.offset());
                return new PsiElement[] {name != null ? name : target};
            }
        }
        return null;
    }

    private static boolean isName(char c) {
        return c == '_' || Character.isLetterOrDigit(c);
    }

    private static String qualifier(CharSequence text, int start) {
        int dot = start - 1;
        if (dot < 0 || text.charAt(dot) != '.') {
            return null;
        }
        int from = dot;
        while (from > 0 && isName(text.charAt(from - 1))) {
            from--;
        }
        return from == dot ? null : text.subSequence(from, dot).toString();
    }
}
