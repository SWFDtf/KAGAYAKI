package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Werkzeugleiste mit Vektor-Icons, gerastert in der Gerätedichte ({@code #1357}). */
public class IconToolbar extends UiNode {

    /** Logische Icon-Größe. */
    public static final float ICON = 24.0f;

    private static final float CELL = 44.0f;

    private final IconThemeManager theme;
    private final Map<VectorIcon, Runnable> actions = new LinkedHashMap<>();
    private float scale = 1.0f;

    /**
     * Erzeugt eine leere Leiste.
     *
     * @param theme Icon-Theme
     */
    public IconToolbar(IconThemeManager theme) {
        this.theme = Objects.requireNonNull(theme, "theme");
    }

    /**
     * Fügt ein Werkzeug an.
     *
     * @param icon   Icon
     * @param action Aktion
     */
    public void add(VectorIcon icon, Runnable action) {
        actions.put(icon, Objects.requireNonNull(action, "action"));
    }

    /**
     * Setzt die Skalierung; muss der Pixeldichte der Pipeline entsprechen.
     *
     * @param value Skalierung 1 bis 3
     */
    public void setScale(float value) {
        scale = Math.clamp(value, IconThemeManager.MIN_SCALE, IconThemeManager.MAX_SCALE);
    }

    /**
     * Liefert die auf ganze Gerätepixel gelegten Icon-Flächen.
     *
     * @return Rechtecke in logischen Einheiten
     */
    public List<Rect2f> iconBounds() {
        List<Rect2f> result = new ArrayList<>();
        float size = IconThemeManager.devicePixels(ICON, scale) / scale;
        for (int i = 0; i < actions.size(); i++) {
            float x = Math.round((getBounds().x() + i * CELL + (CELL - ICON) / 2.0f) * scale) / scale;
            float y = Math.round((getBounds().y() + (CELL - ICON) / 2.0f) * scale) / scale;
            result.add(new Rect2f(x, y, size, size));
        }
        return result;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        int index = (int) ((lx - getBounds().x()) / CELL);
        List<Runnable> list = List.copyOf(actions.values());
        if (index < 0 || index >= list.size()) {
            return false;
        }
        list.get(index).run();
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        List<Rect2f> bounds = iconBounds();
        int i = 0;
        for (VectorIcon icon : actions.keySet()) {
            Rect2f r = bounds.get(i++);
            pipeline.drawTexturedQuad(
                    theme.texture(icon, IconThemeManager.devicePixels(ICON, scale)).getTextureId(),
                    r.x(), r.y(), r.width(), r.height());
        }
    }
}
