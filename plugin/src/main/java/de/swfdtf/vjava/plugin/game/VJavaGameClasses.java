package de.swfdtf.vjava.plugin.game;

import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileVisitor;
import com.intellij.psi.PsiFile;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaProjectRoot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The game's own {@code .java} classes as scripts see them: names from {@code @Java import {…}} in any script and
 * their {@code @VJava} methods.
 */
public final class VJavaGameClasses {

    private static final Pattern IMPORT = Pattern.compile("(?m)^\\s*@Java\\s+import\\s*\\{([^{}]*)\\}");
    private static final Pattern METHOD = Pattern.compile("@(?:de\\.swfdtf\\.game\\.)?VJava\\b"
            + "(?:\\s*@[\\w.]+(?:\\([^)]*\\))?)*"
            + "\\s*(?:(?:public|protected|private|static|final|synchronized)\\s+)*(?:<[^>]*>\\s*)?"
            + "([\\w$.]+(?:\\s*<[^(;{=]*>)?(?:\\s*\\[\\])*)\\s+([\\w$]+)\\s*\\(([^)]*)\\)");
    private static final Pattern COMMENT_OR_STRING = Pattern.compile(
            "(?s)//[^\\n]*|/\\*.*?\\*/|\"\"\".*?\"\"\"|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'");
    private static final Set<String> SKIPPED = Set.of("lib", "test", "tests", "build", "out", "dist", "saves");

    /** A {@code @VJava} method; {@code offset} points at its name. */
    public record Method(String name, String parameters, String returnType, int offset) {
    }

    private VJavaGameClasses() {
    }

    /** @return the {@code .java} methods annotated with {@code @VJava} */
    public static List<Method> methods(@NotNull CharSequence source) {
        // Blank out comments and strings without moving offsets.
        StringBuilder code = new StringBuilder(source);
        Matcher hidden = COMMENT_OR_STRING.matcher(source);
        while (hidden.find()) {
            for (int i = hidden.start(); i < hidden.end(); i++) {
                if (code.charAt(i) != '\n') {
                    code.setCharAt(i, ' ');
                }
            }
        }
        List<Method> methods = new ArrayList<>();
        Matcher matcher = METHOD.matcher(code);
        while (matcher.find()) {
            methods.add(new Method(matcher.group(2), matcher.group(3).strip().replaceAll("\\s+", " "),
                    matcher.group(1).strip(), matcher.start(2)));
        }
        return methods;
    }

    /** @return simple name to imported name ({@code pkg.Name}) for all scripts of the project */
    public static Map<String, String> imports(@NotNull PsiFile context) {
        Map<String, String> result = new LinkedHashMap<>();
        List<PsiFile> scripts = new ArrayList<>(VJavaFiles.all(context.getProject()));
        scripts.add(context);
        for (PsiFile script : scripts) {
            Matcher matcher = IMPORT.matcher(script.getViewProvider().getContents());
            while (matcher.find()) {
                for (String name : matcher.group(1).split(",")) {
                    String imported = name.strip();
                    if (!imported.isEmpty()) {
                        result.put(imported.substring(imported.lastIndexOf('.') + 1), imported);
                    }
                }
            }
        }
        return result;
    }

    /**
     * @return the imported class of a qualifier: the class name itself or a variable assigned with
     *         {@code name = Class(…)} or {@code name = new Class(…)}; {@code null} if unknown
     */
    public static @Nullable String classOf(@NotNull PsiFile context, @NotNull String qualifier) {
        Map<String, String> imports = imports(context);
        if (imports.containsKey(qualifier)) {
            return imports.get(qualifier);
        }
        Matcher assignment = Pattern.compile("(?<![\\w.])" + Pattern.quote(qualifier) + "\\s*=\\s*(?:new\\s+)?([\\w.]+)\\s*\\(")
                .matcher(context.getViewProvider().getContents());
        while (assignment.find()) {
            String type = assignment.group(1);
            String imported = imports.get(type.substring(type.lastIndexOf('.') + 1));
            if (imported != null) {
                return imported;
            }
        }
        return null;
    }

    /** @return the {@code .java} file of an imported class in the game project or {@code null} */
    public static @Nullable VirtualFile javaFile(@NotNull PsiFile context, @NotNull String imported) {
        VirtualFile root = VJavaProjectRoot.of(context);
        if (root == null) {
            VirtualFile script = context.getOriginalFile().getVirtualFile();
            root = script == null ? null : script.getParent();
        }
        if (root == null) {
            return null;
        }
        String path = imported.replace('.', '/') + ".java";
        boolean qualified = imported.indexOf('.') >= 0;
        VirtualFile[] found = {qualified ? root.findFileByRelativePath(path) : null};
        VirtualFile base = root;
        if (found[0] == null) {
            VfsUtilCore.visitChildrenRecursively(root, new VirtualFileVisitor<Void>() {
                @Override
                public boolean visitFile(@NotNull VirtualFile file) {
                    if (file.isDirectory()) {
                        return file.equals(base)
                                || !file.getName().startsWith(".") && !SKIPPED.contains(file.getName());
                    }
                    if (found[0] == null && file.getName().equals(path.substring(path.lastIndexOf('/') + 1))) {
                        found[0] = file;
                    }
                    return true;
                }
            });
        }
        return found[0];
    }

    /** @return the {@code @VJava} methods of an imported class */
    public static List<Method> methodsOf(@NotNull PsiFile context, @NotNull String imported) {
        VirtualFile file = javaFile(context, imported);
        if (file == null) {
            return List.of();
        }
        try {
            return methods(VfsUtilCore.loadText(file));
        } catch (IOException e) {
            return List.of();
        }
    }
}
