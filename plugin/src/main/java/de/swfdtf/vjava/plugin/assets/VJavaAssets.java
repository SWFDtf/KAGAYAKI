package de.swfdtf.vjava.plugin.assets;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaProjectRoot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Image and character definitions of the project and the resolution of asset paths ({@code #5353}, {@code #5354}).
 */
public final class VJavaAssets {

    /** A {@code define x = Character(...)}. */
    public record Character(String id, String name, String color, String imageTag, String textboxSkin) {
    }

    /** Definitions of all scripts: image name ({@code tag attr}) to path, character id to character. */
    public record Definitions(Map<String, String> images, Map<String, Character> characters) {
    }

    private static final Pattern IMAGE = Pattern.compile("(?m)^\\s*image\\s+([\\w ]+?)\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern CHARACTER =
            Pattern.compile("(?m)^\\s*define\\s+(\\w+)\\s*=\\s*Character\\s*\\((.*)\\)\\s*$");
    private static final Pattern NAME = Pattern.compile("^\\s*\"([^\"]*)\"");

    private VJavaAssets() {
    }

    /** @return the definitions of the project, cached until any file changes */
    public static @NotNull Definitions definitions(@NotNull PsiFile context) {
        Project project = context.getProject(); // the provider must not keep the file alive
        return CachedValuesManager.getManager(project).getCachedValue(project, () -> {
            Map<String, String> images = new LinkedHashMap<>();
            Map<String, Character> characters = new LinkedHashMap<>();
            for (PsiFile file : VJavaFiles.all(project)) {
                scan(file.getViewProvider().getContents(), images, characters);
            }
            return CachedValueProvider.Result.create(new Definitions(images, characters),
                    PsiModificationTracker.MODIFICATION_COUNT);
        });
    }

    private static void scan(CharSequence text, Map<String, String> images, Map<String, Character> characters) {
        for (Matcher m = IMAGE.matcher(text); m.find(); ) {
            images.put(m.group(1).strip().replaceAll("\\s+", " "), m.group(2));
        }
        for (Matcher m = CHARACTER.matcher(text); m.find(); ) {
            String args = m.group(2);
            Matcher name = NAME.matcher(args);
            characters.put(m.group(1), new Character(m.group(1), name.find() ? name.group(1) : "",
                    argument(args, "color"), argument(args, "image"), argument(args, "textbox")));
        }
    }

    private static String argument(String args, String key) {
        Matcher m = Pattern.compile("\\b" + key + "\\s*=\\s*\"([^\"]*)\"").matcher(args);
        return m.find() ? m.group(1) : null;
    }

    /** @return the file of an asset path, relative to the game project (else to the script's directory) */
    public static @Nullable VirtualFile resolve(@NotNull PsiFile context, @Nullable String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        VirtualFile script = context.getOriginalFile().getVirtualFile();
        if (script == null) {
            return null;
        }
        VirtualFile root = VJavaProjectRoot.of(context);
        VirtualFile base = root != null ? root : script.getParent();
        VirtualFile found = base == null ? null : base.findFileByRelativePath(path);
        return found == null || found.isDirectory() ? null : found;
    }
}
