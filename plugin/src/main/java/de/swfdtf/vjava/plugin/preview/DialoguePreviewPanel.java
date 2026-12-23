package de.swfdtf.vjava.plugin.preview;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorManagerEvent;
import com.intellij.openapi.fileEditor.FileEditorManagerListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiFile;
import de.swfdtf.vjava.plugin.lang.VJavaPsiFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.RenderingHints;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.swing.ImageIcon;

/**
 * Draws the dialogue line under the caret on a 16:9 stage with the ADV textbox geometry of the engine
 * (1920x1080, box at 140/790, 1640x250) and follows every caret movement ({@code #5353}).
 */
public final class DialoguePreviewPanel extends JPanel {

    private final Project project;
    private final Map<String, Image> images = new HashMap<>();
    private DialoguePreviewModel model;

    public DialoguePreviewPanel(@NotNull Project project, @NotNull Disposable parent) {
        this.project = project;
        setPreferredSize(new Dimension(480, 270));
        EditorFactory.getInstance().getEventMulticaster().addCaretListener(new CaretListener() {
            @Override
            public void caretPositionChanged(@NotNull CaretEvent event) {
                update(event.getEditor());
            }
        }, parent);
        project.getMessageBus().connect(parent).subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER,
                new FileEditorManagerListener() {
                    @Override
                    public void selectionChanged(@NotNull FileEditorManagerEvent event) {
                        update(FileEditorManager.getInstance(project).getSelectedTextEditor());
                    }
                });
        update(FileEditorManager.getInstance(project).getSelectedTextEditor());
    }

    /** @return the shown line or {@code null} */
    public @Nullable DialoguePreviewModel model() {
        return model;
    }

    private void update(@Nullable Editor editor) {
        if (editor == null || editor.getProject() != project) {
            return;
        }
        PsiDocumentManager documents = PsiDocumentManager.getInstance(project);
        PsiFile file = documents.getPsiFile(editor.getDocument());
        if (!(file instanceof VJavaPsiFile)) {
            return;
        }
        model = DialoguePreviewModel.at(file, editor.getDocument().getImmutableCharSequence(),
                editor.getCaretModel().getOffset());
        repaint();
    }

    private @Nullable Image image(@Nullable VirtualFile file) {
        if (file == null) {
            return null;
        }
        return images.computeIfAbsent(file.getPath() + '@' + file.getModificationStamp(), key -> {
            try {
                ImageIcon icon = new ImageIcon(file.contentsToByteArray());
                return icon.getImageLoadStatus() == MediaTracker.COMPLETE ? icon.getImage() : null;
            } catch (IOException e) {
                return null;
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            double scale = Math.min(getWidth() / 1920.0, getHeight() / 1080.0);
            g.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
            g.scale(scale, scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0x0d0e14));
            g.fillRect(0, 0, 1920, 1080);
            if (model != null) {
                paintLine(g, model);
            }
        } finally {
            g.dispose();
        }
    }

    private void paintLine(Graphics2D g, DialoguePreviewModel line) {
        Image sprite = image(line.sprite());
        if (sprite != null) {
            double fit = Math.min(1.0, 1080.0 / sprite.getHeight(null));
            int width = (int) (sprite.getWidth(null) * fit);
            int height = (int) (sprite.getHeight(null) * fit);
            g.drawImage(sprite, (1920 - width) / 2, 1080 - height, width, height, null);
        }
        Image skin = image(line.textbox());
        if (skin != null) {
            g.drawImage(skin, 140, 790, 1640, 250, null);
        } else {
            g.setColor(new Color(0x16, 0x18, 0x22, 0xd9));
            g.fillRoundRect(140, 790, 1640, 250, 24, 24);
            g.setColor(new Color(0x2e334a));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(140, 790, 1640, 250, 24, 24);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 40));
        g.setColor(color(line.color(), 0x58a6ff));
        g.drawString(line.speaker(), 180, 850);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 36));
        g.setColor(new Color(0xf0f6fc));
        FontMetrics metrics = g.getFontMetrics();
        StringBuilder row = new StringBuilder();
        int y = 915;
        for (String word : line.text().split(" ")) {
            if (row.length() > 0 && metrics.stringWidth(row + " " + word) > 1560) {
                g.drawString(row.toString(), 180, y);
                y += metrics.getHeight();
                row.setLength(0);
            }
            row.append(row.length() == 0 ? "" : " ").append(word);
        }
        g.drawString(row.toString(), 180, y);
    }

    private static Color color(String hex, int fallback) {
        if (hex != null && hex.matches("#[0-9a-fA-F]{6}")) {
            return new Color(Integer.parseInt(hex.substring(1), 16));
        }
        return new Color(fallback);
    }
}
