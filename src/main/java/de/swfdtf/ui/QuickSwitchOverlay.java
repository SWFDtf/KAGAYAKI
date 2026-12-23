package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * {@code Ctrl+Tab}-Overlay über zuletzt fokussierte Dokumente und Werkzeugfenster ({@code #1299}).
 * Loslassen von {@code Ctrl} aktiviert das markierte Ziel und übergibt den Fokus.
 */
public final class QuickSwitchOverlay extends UiNode {

    private record Target(String id, String title, UiNode node, Runnable activate) {
    }

    private static final float WIDTH = 420.0f;
    private static final float ROW = 28.0f;

    private final Map<String, Target> targets = new LinkedHashMap<>();
    private final List<String> recent = new ArrayList<>();
    private IntPredicate keyState;
    private boolean open;
    private int selected;

    /** Erzeugt das geschlossene Overlay. */
    public QuickSwitchOverlay() {
        setVisible(false);
    }

    /**
     * Registriert ein Ziel.
     *
     * @param id       Kennung
     * @param title    Anzeigetitel
     * @param node     Knoten, der den Tastaturfokus erhält
     * @param activate holt das Ziel nach vorn
     */
    public void register(String id, String title, UiNode node, Runnable activate) {
        targets.put(id, new Target(id, title, node, activate));
        if (!recent.contains(id)) {
            recent.add(id);
        }
    }

    /**
     * Meldet, dass ein Ziel fokussiert wurde.
     *
     * @param id Kennung
     */
    public void touched(String id) {
        if (recent.remove(id)) {
            recent.add(0, id);
        }
    }

    /**
     * Liefert die Kennungen, zuletzt fokussierte zuerst.
     *
     * @return MRU-Liste
     */
    public List<String> order() {
        return List.copyOf(recent);
    }

    /**
     * Liefert die markierte Kennung.
     *
     * @return Kennung oder {@code null}, falls geschlossen
     */
    public String selection() {
        return open ? recent.get(selected) : null;
    }

    /**
     * Setzt die Tastenabfrage (z. B. {@code input::isKeyDown}), über die {@link #update(double)} das Loslassen
     * von {@code Ctrl} erkennt.
     *
     * @param isKeyDown Abfrage je GLFW-Taste
     */
    public void setKeyState(IntPredicate isKeyDown) {
        keyState = isKeyDown;
    }

    @Override
    public boolean dispatchKeyPressed(int key, int mods) {
        if (key == GLFW.GLFW_KEY_TAB && (mods & GLFW.GLFW_MOD_CONTROL) != 0 && !recent.isEmpty()) {
            int step = (mods & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1;
            selected = Math.floorMod((open ? selected : 0) + step, recent.size());
            open = true;
            setVisible(true);
            return true;
        }
        if (open && key == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return open;
    }

    /**
     * Verarbeitet das Loslassen einer Taste.
     *
     * @param key GLFW-Taste
     */
    public void keyReleased(int key) {
        if (open && (key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL)) {
            commit();
        }
    }

    @Override
    public void update(double dt) {
        if (open && keyState != null && !keyState.test(GLFW.GLFW_KEY_LEFT_CONTROL)
                && !keyState.test(GLFW.GLFW_KEY_RIGHT_CONTROL)) {
            commit();
        }
        super.update(dt);
    }

    private void commit() {
        Target target = targets.get(recent.get(selected));
        close();
        targets.values().forEach(t -> t.node.setFocused(false));
        target.activate.run();
        target.node.setFocused(true);
        touched(target.id);
    }

    private void close() {
        open = false;
        setVisible(false);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!open || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        float x = b.x() + (b.width() - WIDTH) / 2;
        float y = b.y() + (b.height() - recent.size() * ROW) / 2;
        UiRenderSupport.drawRect(pipeline, x - 8, y - 8, WIDTH + 16, recent.size() * ROW + 16,
                ThemePalette.ELEVATED, 0.97f);
        for (int i = 0; i < recent.size(); i++) {
            if (i == selected) {
                UiRenderSupport.drawRect(pipeline, x, y + i * ROW, WIDTH, ROW, ThemePalette.ACTIVE_SELECTED, 1.0f);
            }
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, targets.get(recent.get(i)).title,
                    x + 10, y + i * ROW + 5, 15.0f, ThemePalette.TEXT_PRIMARY, false);
        }
    }
}
