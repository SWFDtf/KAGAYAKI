package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Lokaler Split-Screen für 2 bis 4 Spieler ({@code #1942}): je Viewport ein eigener {@link ScreenManager}
 * mit eigenem Fokus und eigenen Modal-Screens; Layout und Zeichnen bleiben im Viewport.
 */
public final class SplitScreenHudLayout {

    private final List<Rect2f> viewports;
    private final List<ScreenManager> managers = new ArrayList<>();

    /**
     * Teilt die Fläche auf.
     *
     * @param players 2 bis 4
     * @param width   logische Breite
     * @param height  logische Höhe
     */
    public SplitScreenHudLayout(int players, float width, float height) {
        this.viewports = partition(players, width, height);
        for (Rect2f viewport : viewports) {
            ScreenManager manager = new ScreenManager();
            manager.setLogicalOrigin(viewport.x(), viewport.y());
            manager.setLogicalSize(viewport.width(), viewport.height());
            managers.add(manager);
        }
    }

    /**
     * Viewports ohne Überlappung: 2 nebeneinander, 3 oben einer und unten zwei, 4 im Raster.
     *
     * @param players 2 bis 4
     * @param width   Breite
     * @param height  Höhe
     * @return Rechtecke je Spieler
     */
    public static List<Rect2f> partition(int players, float width, float height) {
        float w = width / 2.0f;
        float h = height / 2.0f;
        return switch (players) {
            case 2 -> List.of(new Rect2f(0, 0, w, height), new Rect2f(w, 0, w, height));
            case 3 -> List.of(new Rect2f(0, 0, width, h), new Rect2f(0, h, w, h), new Rect2f(w, h, w, h));
            case 4 -> List.of(new Rect2f(0, 0, w, h), new Rect2f(w, 0, w, h),
                    new Rect2f(0, h, w, h), new Rect2f(w, h, w, h));
            default -> throw new IllegalArgumentException("2 bis 4 Spieler: " + players);
        };
    }

    /**
     * Liefert die Spielerzahl.
     *
     * @return Anzahl
     */
    public int players() {
        return viewports.size();
    }

    /**
     * Liefert den Viewport eines Spielers.
     *
     * @param player ab 0
     * @return Rechteck
     */
    public Rect2f viewport(int player) {
        return viewports.get(player);
    }

    /**
     * Liefert den Screen-Stapel eines Spielers (eigener Fokus, eigene Modals).
     *
     * @param player ab 0
     * @return Stapel
     */
    public ScreenManager manager(int player) {
        return managers.get(player);
    }

    /**
     * Aktualisiert einen Spieler mit dessen Eingabe.
     *
     * @param player ab 0
     * @param dt     Sekunden
     * @param input  Eingabe dieses Spielers oder {@code null}
     */
    public void update(int player, double dt, InputManager input) {
        managers.get(player).update(dt, input);
    }

    /**
     * Zeichnet alle Spieler, jeweils auf den eigenen Viewport beschnitten.
     *
     * @param pipeline       Pipeline
     * @param fontManager    Schriften
     * @param textureManager Texturen
     * @param elapsedSeconds Zeit
     */
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        for (int i = 0; i < managers.size(); i++) {
            UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, viewports.get(i));
            try {
                managers.get(i).render(pipeline, fontManager, textureManager, elapsedSeconds);
            } finally {
                UiRenderSupport.popScissor(pipeline, scissor);
            }
        }
    }
}
