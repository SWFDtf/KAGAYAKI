package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Buff-/Debuff-Leiste ({@code #1874}) mit Stapelzahl, Restsekunden und radialem Cooldown-Sweep. Der abgelaufene
 * Anteil wird als Uhrzeigersektor gezeichnet und per GPU-Scissor auf das Icon beschnitten. Läuft ein Effekt aus,
 * gleiten die Nachbarn per Feder nach, statt zu springen.
 */
public final class StatusEffectBarWidget extends UiNode {

    /** Kantenlänge eines Icons. */
    public static final float ICON = 48.0f;

    private static final float GAP = 8.0f;

    private static final class Effect {
        private String colorHex;
        private String iconPath;
        private double duration;
        private double remaining;
        private int stacks;
        private final UiMotion.Value x;

        Effect(double offset) {
            this.x = new UiMotion.Value(offset, 1.0, 0.3);
        }
    }

    private final Map<String, Effect> effects = new LinkedHashMap<>();
    private boolean reduceMotion;

    /** Erzeugt das Widget ohne Inhalt. */
    public StatusEffectBarWidget() {
    }

    /**
     * Fügt einen Effekt hinzu oder erneuert ihn.
     *
     * @param id       Kennung
     * @param iconPath Texturpfad (darf {@code null} sein)
     * @param colorHex Hintergrundfarbe
     * @param seconds  Dauer
     * @param stacks   Stapelzahl
     */
    public void apply(String id, String iconPath, String colorHex, double seconds, int stacks) {
        Effect effect = effects.computeIfAbsent(id, key -> new Effect(effects.size() * (ICON + GAP)));
        effect.iconPath = iconPath;
        effect.colorHex = colorHex;
        effect.duration = seconds;
        effect.remaining = seconds;
        effect.stacks = stacks;
    }

    /**
     * Schaltet „Bewegung reduzieren“: Nachbarn springen.
     *
     * @param reduce {@code true} für keine Bewegung
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /**
     * Aktive Effekte in Anzeigereihenfolge.
     *
     * @return Kennungen
     */
    public List<String> activeIds() {
        return List.copyOf(effects.keySet());
    }

    /**
     * Angezeigte x-Position eines Icons relativ zur Leiste.
     *
     * @param id Kennung
     * @return x
     */
    public double iconX(String id) {
        return effects.get(id).x.get();
    }

    /**
     * Abgelaufener Winkel des Sweeps.
     *
     * @param id Kennung
     * @return Grad in {@code [0, 360]}
     */
    public float sweepDegrees(String id) {
        Effect e = effects.get(id);
        return (float) (360.0 * (1.0 - e.remaining / e.duration));
    }

    /**
     * Beschriftung: Restsekunden (aufgerundet) und Stapel.
     *
     * @param id Kennung
     * @return z. B. {@code "3s x2"}
     */
    public String label(String id) {
        Effect e = effects.get(id);
        return (long) Math.ceil(e.remaining) + "s" + (e.stacks > 1 ? " x" + e.stacks : "");
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        effects.values().removeIf(e -> (e.remaining -= dt) <= 0.0);
        int index = 0;
        for (Effect e : effects.values()) {
            double target = index++ * (ICON + GAP);
            if (reduceMotion) {
                e.x.snap(target);
            } else {
                e.x.target(target);
                e.x.advance(dt);
            }
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        float alpha = getAlpha();
        for (Map.Entry<String, Effect> entry : effects.entrySet()) {
            Effect e = entry.getValue();
            Rect2f icon = new Rect2f(getBounds().x() + (float) e.x.get(), getBounds().y(), ICON, ICON);
            UiRenderSupport.drawRect(pipeline, icon.x(), icon.y(), ICON, ICON, e.colorHex, alpha);
            UiRenderSupport.drawTexture(pipeline, textureManager, e.iconPath, icon, null, alpha);
            HudPaint.sector(pipeline, icon.x() + ICON / 2, icon.y() + ICON / 2, 0.0f, ICON, 0.0f,
                    sweepDegrees(entry.getKey()), "#000000", alpha * 0.65f, icon);
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, label(entry.getKey()),
                    new Rect2f(icon.x(), icon.y() + ICON + 2, ICON + GAP, 18), 13, ThemePalette.TEXT_PRIMARY, alpha);
        }
    }
}
