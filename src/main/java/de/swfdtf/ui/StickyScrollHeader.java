package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Fixiert die umschließenden Block-Kopfzeilen am oberen Editorrand ({@code #1255}). Ein Klick springt zur Zeile.
 *
 * <p>Bezugszeile ist die Cursorzeile; fixiert werden alle umschließenden Kopfzeilen, die oberhalb des sichtbaren
 * Ausschnitts liegen.</p>
 */
public final class StickyScrollHeader extends UiNode {

    private static final float FONT_SIZE = 13.0f;

    private final SmartCodeTextArea editor;

    StickyScrollHeader(SmartCodeTextArea editor) {
        this.editor = Objects.requireNonNull(editor, "editor");
    }

    /**
     * Liefert die fixierten Kopfzeilen von außen nach innen.
     *
     * @return Blöcke
     */
    public List<ScriptOutline.Block> headers() {
        if (editor.rowCount() == 0) {
            return List.of();
        }
        int top = editor.logicalLineOfRow(editor.topRow());
        return ScriptOutline.of(editor.getText()).path(editor.caretLine()).stream()
                .filter(b -> b.line() < top).toList();
    }

    /**
     * Liefert das Rechteck einer fixierten Zeile.
     *
     * @param index Position in {@link #headers()}
     * @return Rechteck
     */
    public Rect2f headerBounds(int index) {
        Rect2f b = editor.getBounds();
        return new Rect2f(b.x(), b.y() + index * RichCodeTextArea.LINE_HEIGHT, b.width(),
                RichCodeTextArea.LINE_HEIGHT);
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        List<ScriptOutline.Block> headers = isVisible() ? headers() : List.of();
        for (int i = 0; i < headers.size(); i++) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && headerBounds(i).contains(lx, ly)) {
                editor.revealLine(headers.get(i).line());
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        List<ScriptOutline.Block> headers = headers();
        for (int i = 0; i < headers.size(); i++) {
            Rect2f r = headerBounds(i);
            UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), r.height(), ThemePalette.ELEVATED, 1.0f);
            CodeTextPainter.draw(pipeline, fontManager, textureManager,
                    " ".repeat(headers.get(i).indent()) + headers.get(i).name() + ":", r.x() + 8.0f, r.y(),
                    FONT_SIZE, ThemePalette.TEXT_PRIMARY, 1.0f);
        }
    }
}
