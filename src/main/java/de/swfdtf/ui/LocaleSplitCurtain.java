package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Sprachvergleich in der Live-Vorschau ({@code #2801}, {@code Shift+F7}): Links vom verschiebbaren Vorhang steht die
 * Quellsprache, rechts davon liegen dieselben Textfelder in der Zielsprache. Es gibt nur einen Spielzustand; die
 * rechte Seite wird in jedem Bild aus den sichtbaren Feldern neu abgeleitet.
 */
public final class LocaleSplitCurtain extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "locale_split_curtain";

    private static final float WIDTH = 1920.0f;

    private final Supplier<List<Screen>> screens;
    private final UnaryOperator<String> translate;
    private final List<TextWidget> right = new ArrayList<>();
    private float curtain = WIDTH / 2.0f;
    private boolean dragging;

    /**
     * Vorhang über die gegebenen Screens.
     *
     * @param screens   aktuell sichtbare Screens
     * @param translate Text der Quellsprache in die Zielsprache
     */
    public LocaleSplitCurtain(Supplier<List<Screen>> screens, UnaryOperator<String> translate) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR, true);
        this.screens = screens;
        this.translate = translate;
        setRoot(new Curtain());
    }

    /**
     * Lage des Vorhangs.
     *
     * @return x in logischen Pixeln
     */
    public float curtain() {
        return curtain;
    }

    /**
     * Felder der Zielsprache, passend zum jetzigen Spielzustand.
     *
     * @return Texte in Zeichenreihenfolge
     */
    public List<TextWidget> translated() {
        right.clear();
        for (Screen screen : screens.get()) {
            if (screen != this && screen.getRoot() != null) {
                collect(screen.getRoot());
            }
        }
        return List.copyOf(right);
    }

    private void collect(UiNode node) {
        if (!node.isVisible()) {
            return;
        }
        if (node instanceof TextWidget widget && !widget.getText().isBlank()) {
            add(widget.getText(), widget.getFontSize(), widget.getBounds());
        } else if (node instanceof TextButton button) {
            add(button.getText(), button.getFontSize(), button.getBounds());
            return;
        }
        for (UiNode child : node.getChildren()) {
            collect(child);
        }
    }

    private void add(String text, float size, Rect2f bounds) {
        TextWidget copy = new TextWidget(translate.apply(text));
        copy.setFontSize(size);
        copy.setColorHex(ThemePalette.TEXT_PRIMARY);
        copy.setBackgroundColorHex(ThemePalette.ELEVATED);
        copy.setBounds(bounds);
        right.add(copy);
    }

    private final class Curtain extends Fixed {
        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                dragging = true;
                curtain = Math.clamp(lx, 0.0f, WIDTH);
            }
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (dragging) {
                curtain = Math.clamp(lx, 0.0f, WIDTH);
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            dragging = false;
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (!UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            pipeline.pushScissor(new Rect2f(curtain, 0.0f, WIDTH - curtain, 1080.0f));
            for (TextWidget widget : translated()) {
                widget.render(pipeline, fontManager, textureManager, elapsedSeconds);
            }
            pipeline.popScissor();
            pipeline.drawRect(curtain - 1.5f, 0.0f, 3.0f, 1080.0f, 1.0f, 0.8f, 0.2f, 1.0f);
        }
    }
}
