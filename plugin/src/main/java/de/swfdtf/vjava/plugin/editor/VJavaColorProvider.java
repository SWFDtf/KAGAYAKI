package de.swfdtf.vjava.plugin.editor;

import com.intellij.openapi.editor.ElementColorProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.lang.VJavaLanguage;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inline color gutter swatch and picker for hex color literals inside {@code .vjava} strings
 * (e.g. {@code "#58a6ff"}, {@code color"#ff8800"}, {@code {color=#ff5555}}).
 */
public final class VJavaColorProvider implements ElementColorProvider {

    private static final Pattern EXACT_HEX = Pattern.compile("^#([0-9a-fA-F]{3,4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$");

    @Override
    public @Nullable Color getColorFrom(@NotNull PsiElement element) {
        if (element.getNode() == null || element.getNode().getElementType() != VJavaTokenTypes.STRING) {
            return null;
        }
        String text = element.getText();
        if (!EXACT_HEX.matcher(text).matches()) {
            return null;
        }
        return parseHexColor(text);
    }

    @Override
    public void setColorTo(@NotNull PsiElement element, @NotNull Color color) {
        if (element.getNode() == null || element.getNode().getElementType() != VJavaTokenTypes.STRING) {
            return;
        }
        String formatted = formatHexColor(color, element.getText().length() == 9 || element.getText().length() == 5);
        PsiFile dummy = PsiFileFactory.getInstance(element.getProject())
                .createFileFromText("color.vjava", VJavaLanguage.INSTANCE, "\"" + formatted + "\"");
        for (PsiElement leaf = PsiTreeUtil.getDeepestFirst(dummy); leaf != null; leaf = PsiTreeUtil.nextLeaf(leaf)) {
            if (leaf.getNode() != null && leaf.getNode().getElementType() == VJavaTokenTypes.STRING
                    && leaf.getText().startsWith("#")) {
                element.replace(leaf);
                return;
            }
        }
    }

    private static @Nullable Color parseHexColor(@NotNull String hex) {
        String digits = hex.substring(1);
        try {
            if (digits.length() == 3 || digits.length() == 4) {
                int r = Integer.parseInt(digits.substring(0, 1), 16) * 17;
                int g = Integer.parseInt(digits.substring(1, 2), 16) * 17;
                int b = Integer.parseInt(digits.substring(2, 3), 16) * 17;
                int a = digits.length() == 4 ? Integer.parseInt(digits.substring(3, 4), 16) * 17 : 255;
                return new Color(r, g, b, a);
            }
            if (digits.length() == 6 || digits.length() == 8) {
                int r = Integer.parseInt(digits.substring(0, 2), 16);
                int g = Integer.parseInt(digits.substring(2, 4), 16);
                int b = Integer.parseInt(digits.substring(4, 6), 16);
                int a = digits.length() == 8 ? Integer.parseInt(digits.substring(6, 8), 16) : 255;
                return new Color(r, g, b, a);
            }
        } catch (NumberFormatException ignored) {
            return null;
        }
        return null;
    }

    private static @NotNull String formatHexColor(@NotNull Color c, boolean includeAlpha) {
        if (includeAlpha || c.getAlpha() != 255) {
            return String.format(Locale.ROOT, "#%02x%02x%02x%02x",
                    c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha());
        }
        return String.format(Locale.ROOT, "#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}
