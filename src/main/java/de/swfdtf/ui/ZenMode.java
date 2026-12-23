package de.swfdtf.ui;

import de.swfdtf.core.PieceTable;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

/**
 * Zen-Mode ({@code #1308}): {@code F11} blendet alle Docks außer der Schreibfläche aus und stellt das vorherige
 * Docking danach exakt wieder her; die Ansicht hält die Schreibzeile mittig und dimmt andere Absätze.
 */
public final class ZenMode {

    /** Schreibfläche mit Typewriter-Scroll. */
    public static final class TypewriterView extends UiNode {
        private static final float LINE = SplitEditorPane.LINE_HEIGHT;
        private final SplitEditorPane editor;
        private boolean dimming = true;

        /**
         * Erzeugt die Ansicht.
         *
         * @param editor Editor, dessen Cursor verfolgt wird
         */
        public TypewriterView(SplitEditorPane editor) {
            this.editor = editor;
            setFocusable(true);
        }

        /**
         * Schaltet das Abdunkeln umliegender Absätze.
         *
         * @param on Zustand
         */
        public void setDimming(boolean on) {
            dimming = on;
        }

        /**
         * Liefert die Oberkante einer Zeile; die Cursorzeile liegt stets vertikal mittig.
         *
         * @param line Zeile
         * @return y-Koordinate
         */
        public float lineTop(int line) {
            int cursorLine = editor.document().table().lineOfOffset(editor.cursor());
            return getBounds().y() + (getBounds().height() - LINE) / 2 + (line - cursorLine) * LINE;
        }

        /**
         * Liefert die Deckkraft einer Zeile.
         *
         * @param line Zeile
         * @return 1 im Absatz des Cursors, sonst gedimmt
         */
        public float lineAlpha(int line) {
            if (!dimming) {
                return 1.0f;
            }
            PieceTable table = editor.document().table();
            int cursorLine = table.lineOfOffset(editor.cursor());
            for (int i = Math.min(line, cursorLine); i <= Math.max(line, cursorLine); i++) {
                if (table.line(i).isBlank() && i != cursorLine) {
                    return 0.35f;
                }
            }
            return 1.0f;
        }

        @Override
        public boolean dispatchCharTyped(char ch) {
            editor.setFocused(true);
            return editor.dispatchCharTyped(ch);
        }

        @Override
        public boolean dispatchKeyPressed(int key, int mods) {
            editor.setFocused(true);
            return editor.dispatchKeyPressed(key, mods);
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            if (!UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            PieceTable table = editor.document().table();
            Rect2f b = getBounds();
            for (int i = 0; i < table.lineCount(); i++) {
                float y = lineTop(i);
                if (y >= b.y() && y + LINE <= b.y() + b.height()) {
                    StudioWidgetPaint.text(pipeline, fontManager, textureManager, table.line(i), b.x() + 48, y, 14.0f,
                            lineAlpha(i) < 1 ? ThemePalette.TEXT_MUTED : ThemePalette.TEXT_PRIMARY, false);
                }
            }
        }
    }

    private final DockWorkspace workspace;
    private final String editorPanel;
    private String saved;

    /**
     * Erzeugt den Umschalter.
     *
     * @param workspace   Docking-Fläche
     * @param editorPanel Panel-ID der Schreibfläche
     */
    public ZenMode(DockWorkspace workspace, String editorPanel) {
        this.workspace = workspace;
        this.editorPanel = editorPanel;
    }

    /**
     * Prüft, ob der Zen-Mode aktiv ist.
     *
     * @return Zustand
     */
    public boolean isActive() {
        return saved != null;
    }

    /** Wechselt zwischen Zen-Mode und vorherigem Docking. */
    public void toggle() {
        if (saved != null) {
            workspace.setDock(DockLayoutEngine.fromJson(saved));
            saved = null;
        } else {
            saved = workspace.dock().toJson();
            workspace.setDock(new DockLayoutEngine(new TabWellNode("zen", java.util.List.of(editorPanel), 0),
                    workspace.dock().splitterThickness()));
        }
    }

    /**
     * Verarbeitet {@code F11}.
     *
     * @param key GLFW-Taste
     * @return {@code true}, falls verbraucht
     */
    public boolean handleKey(int key) {
        if (key != GLFW.GLFW_KEY_F11) {
            return false;
        }
        toggle();
        return true;
    }
}
