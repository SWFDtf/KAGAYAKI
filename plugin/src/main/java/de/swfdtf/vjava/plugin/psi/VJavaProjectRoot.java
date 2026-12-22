package de.swfdtf.vjava.plugin.psi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Game project of a script: the nearest directory with {@code project.vjava.json}.
 */
public final class VJavaProjectRoot {

    private static final String DESCRIPTOR = "project.vjava.json";

    private VJavaProjectRoot() {
    }

    /** @return the game project directory of the file or {@code null} */
    public static @Nullable VirtualFile of(@NotNull PsiFile file) {
        VirtualFile virtual = file.getOriginalFile().getVirtualFile();
        for (VirtualFile dir = virtual == null ? null : virtual.getParent(); dir != null; dir = dir.getParent()) {
            if (dir.findChild(DESCRIPTOR) != null) {
                return dir;
            }
        }
        return null;
    }

    /** @return the entry label of the project ({@code start} if not configured) */
    public static @NotNull String entryLabel(@Nullable VirtualFile root) {
        VirtualFile descriptor = root == null ? null : root.findChild(DESCRIPTOR);
        if (descriptor != null) {
            try {
                JsonElement json = JsonParser.parseString(VfsUtilCore.loadText(descriptor));
                if (json instanceof JsonObject object && object.get("entryLabel") != null
                        && !object.get("entryLabel").getAsString().isBlank()) {
                    return object.get("entryLabel").getAsString().strip();
                }
            } catch (IOException | JsonParseException | UnsupportedOperationException e) {
                return "start";
            }
        }
        return "start";
    }
}
