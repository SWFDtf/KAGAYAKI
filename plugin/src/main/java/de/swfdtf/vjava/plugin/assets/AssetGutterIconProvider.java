package de.swfdtf.vjava.plugin.assets;

import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.LineMarkerProvider;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.editor.markup.GutterIconRenderer;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.Pair;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.TokenType;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Image;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

/**
 * Gutter icons at asset references ({@code #5354}): a miniature for images, a play button for audio files.
 */
public final class AssetGutterIconProvider implements LineMarkerProvider {

    private static final Set<String> IMAGES = Set.of("png", "jpg", "jpeg", "gif");
    private static final Set<String> AUDIO = Set.of("wav", "ogg");
    private static final int SIZE = 16;
    private static final Key<Pair<Long, Icon>> MINIATURE = Key.create("vjava.miniature");

    @Override
    public @Nullable LineMarkerInfo<?> getLineMarkerInfo(@NotNull PsiElement element) {
        if (element.getFirstChild() != null) {
            return null;
        }
        String path = stringStartingAt(element);
        if (path == null) {
            path = imageNameReference(element);
        }
        if (path == null) {
            return null;
        }
        VirtualFile asset = VJavaAssets.resolve(element.getContainingFile(), path);
        if (asset == null || asset.getExtension() == null) {
            return null;
        }
        String extension = asset.getExtension().toLowerCase(Locale.ROOT);
        if (AUDIO.contains(extension)) {
            return marker(element, AllIcons.Actions.Execute, "Play " + asset.getName(),
                    () -> AudioPreviewPlayer.play(element.getProject(), asset));
        }
        if (IMAGES.contains(extension)) {
            Icon icon = miniature(asset);
            return icon == null ? null : marker(element, icon, asset.getName(),
                    () -> FileEditorManager.getInstance(element.getProject()).openFile(asset, true));
        }
        return null;
    }

    private static LineMarkerInfo<PsiElement> marker(PsiElement element, Icon icon, String tooltip, Runnable click) {
        return new LineMarkerInfo<>(element, element.getTextRange(), icon, e -> tooltip, (event, psi) -> click.run(),
                GutterIconRenderer.Alignment.LEFT, () -> tooltip);
    }

    private static boolean isString(PsiElement e) {
        return e != null && e.getNode().getElementType() == VJavaTokenTypes.STRING;
    }

    /** The lexer splits a literal into quote, content and quote; the marker sits on the opening quote. */
    private static @Nullable String stringStartingAt(PsiElement quote) {
        if (!isString(quote) || isString(quote.getPrevSibling())
                || !(quote.textMatches("\"") || quote.textMatches("'"))) {
            return null;
        }
        StringBuilder value = new StringBuilder();
        for (PsiElement e = quote.getNextSibling(); isString(e); e = e.getNextSibling()) {
            if (e.textMatches(quote.getText())) {
                return value.toString();
            }
            value.append(e.getText());
        }
        return null;
    }

    /** {@code scene bg} and {@code show tag attribute} refer to {@code image} definitions. */
    private static @Nullable String imageNameReference(PsiElement element) {
        if (!element.textMatches("scene") && !element.textMatches("show")) {
            return null;
        }
        StringBuilder name = new StringBuilder();
        String path = null;
        var images = VJavaAssets.definitions(element.getContainingFile()).images();
        for (PsiElement e = element.getNextSibling(); e != null && !e.textContains('\n');
                e = e.getNextSibling()) {
            if (e.getNode().getElementType() == TokenType.WHITE_SPACE) {
                continue;
            }
            name.append(name.length() == 0 ? "" : " ").append(e.getText());
            String found = images.get(name.toString());
            if (found != null) {
                path = found;
            }
        }
        return path;
    }

    private static @Nullable Icon miniature(VirtualFile file) {
        Pair<Long, Icon> cached = file.getUserData(MINIATURE);
        if (cached != null && cached.first == file.getModificationStamp()) {
            return cached.second;
        }
        try {
            ImageIcon full = new ImageIcon(file.contentsToByteArray());
            if (full.getIconWidth() <= 0) {
                return null;
            }
            double scale = (double) SIZE / Math.max(full.getIconWidth(), full.getIconHeight());
            Icon icon = new ImageIcon(full.getImage().getScaledInstance(
                    Math.max(1, (int) (full.getIconWidth() * scale)),
                    Math.max(1, (int) (full.getIconHeight() * scale)), Image.SCALE_SMOOTH));
            file.putUserData(MINIATURE, Pair.create(file.getModificationStamp(), icon));
            return icon;
        } catch (IOException e) {
            return null;
        }
    }
}
