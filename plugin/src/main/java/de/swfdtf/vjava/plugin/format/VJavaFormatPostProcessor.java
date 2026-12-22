package de.swfdtf.vjava.plugin.format;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.impl.source.codeStyle.PostFormatProcessor;
import de.swfdtf.tools.FormatterConfig;
import de.swfdtf.tools.VJavaFormatter;
import de.swfdtf.vjava.plugin.lang.VJavaPsiFile;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;

/**
 * "Reformat Code" for vJava files ({@code #5284}): the whole file is formatted by the engine's {@link VJavaFormatter}
 * with the configuration {@code vjfmt} would use, so both write the same bytes. Partial ranges stay untouched.
 */
public final class VJavaFormatPostProcessor implements PostFormatProcessor {

    private static final Logger LOG = Logger.getInstance(VJavaFormatPostProcessor.class);

    @Override
    public @NotNull PsiElement processElement(@NotNull PsiElement source, @NotNull CodeStyleSettings settings) {
        return source;
    }

    @Override
    public @NotNull TextRange processText(@NotNull PsiFile source, @NotNull TextRange range,
                                          @NotNull CodeStyleSettings settings) {
        if (!(source instanceof VJavaPsiFile)) {
            return range;
        }
        Project project = source.getProject();
        Document document = source.getViewProvider().getDocument();
        if (document == null) {
            return range;
        }
        String text = document.getText();
        if (!text.substring(0, Math.min(range.getStartOffset(), text.length())).isBlank()
                || !text.substring(Math.min(range.getEndOffset(), text.length())).isBlank()) {
            return range;
        }
        String formatted;
        try {
            formatted = VJavaFormatter.format(text, config(source, settings));
        } catch (IOException | FormatterConfig.FormatterConfigException e) {
            LOG.warn("vjfmt configuration of " + source.getName() + ": " + e.getMessage());
            return range;
        }
        VirtualFile file = source.getOriginalFile().getVirtualFile();
        if (file != null) {
            keepOutput(file);
        }
        if (!formatted.equals(text)) {
            replaceChanged(document, text, formatted);
            PsiDocumentManager.getInstance(project).commitDocument(document);
        }
        return new TextRange(0, formatted.length());
    }

    /** vjfmt writes LF only and keeps whitespace inside Java blocks: the editor must not change either on save. */
    private static void keepOutput(VirtualFile file) {
        file.setDetectedLineSeparator("\n");
        com.intellij.openapi.editor.impl.TrailingSpacesStripper.setEnabled(file, false);
    }

    private static void replaceChanged(Document document, String before, String after) {
        int prefix = 0;
        int max = Math.min(before.length(), after.length());
        while (prefix < max && before.charAt(prefix) == after.charAt(prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < max - prefix
                && before.charAt(before.length() - 1 - suffix) == after.charAt(after.length() - 1 - suffix)) {
            suffix++;
        }
        document.replaceString(prefix, before.length() - suffix, after.substring(prefix, after.length() - suffix));
    }

    private static FormatterConfig config(PsiFile source, CodeStyleSettings settings) throws IOException {
        VJavaCodeStyleSettings custom = settings.getCustomSettings(VJavaCodeStyleSettings.class);
        if (custom.OVERRIDE_PROJECT_FILE) {
            return custom.toConfig();
        }
        VirtualFile file = source.getOriginalFile().getVirtualFile();
        String base = source.getProject().getBasePath();
        if (file == null || base == null || !file.isInLocalFileSystem()) {
            return FormatterConfig.DEFAULTS;
        }
        Path path = file.toNioPath();
        // like vjfmt: search .vjavafmt.toml up to the root; a file outside the project is its own root
        return FormatterConfig.resolve(path, path.startsWith(base) ? Path.of(base) : path.getParent());
    }
}
