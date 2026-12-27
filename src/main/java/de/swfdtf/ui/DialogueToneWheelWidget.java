package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Tonfall-Rad für Antworten ({@code #1971}): jedes Segment liegt auf einer Zifferntaste (1 bis 8, oben beginnend im
 * Uhrzeigersinn) und auf einem Stick-Winkel, mit einem Haltungs-Icon.
 */
public final class DialogueToneWheelWidget extends RadialMenuWidget {

    /** Haltung. */
    public enum Tone {
        /** Diplomatisch: Waage. */
        DIPLOMATIC("Diplomatisch"),
        /** Direkt: Pfeil. */
        DIRECT("Direkt"),
        /** Humorvoll: Lachen. */
        HUMOROUS("Humorvoll"),
        /** Skeptisch: schiefer Mund. */
        SKEPTICAL("Skeptisch");

        private final String label;

        Tone(String label) {
            this.label = label;
        }

        /**
         * Anzeigename.
         *
         * @return Name
         */
        public String label() {
            return label;
        }
    }

    private static final float ICON_RADIUS = 70.0f;

    private final List<Tone> tones;

    /**
     * Erzeugt das Rad und öffnet es.
     *
     * @param tones    angebotene Haltungen, 2 bis 8
     * @param onChoose Empfänger der Wahl
     */
    public DialogueToneWheelWidget(List<Tone> tones, Consumer<Tone> onChoose) {
        super(items(tones, Objects.requireNonNull(onChoose, "onChoose")));
        this.tones = List.copyOf(tones);
        setPreferredSize(320.0f, 320.0f);
        setFocusable(true);
        setSlowMotionScale(1.0f);
        open();
    }

    private static List<Item> items(List<Tone> tones, Consumer<Tone> onChoose) {
        if (tones.size() < 2 || tones.size() > 8 || tones.stream().distinct().count() != tones.size()) {
            throw new IllegalArgumentException("2 bis 8 verschiedene Haltungen: " + tones);
        }
        List<Item> items = new ArrayList<>();
        for (Tone tone : tones) {
            items.add(new Item((items.size() + 1) + " " + tone.label(), () -> onChoose.accept(tone), List.of()));
        }
        return items;
    }

    /**
     * Vom Stick oder Zeiger markierte Haltung.
     *
     * @return Haltung oder {@code null}
     */
    public Tone highlighted() {
        return getSelectedIndex() < 0 ? null : tones.get(getSelectedIndex());
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        int digit = key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_9 ? key - GLFW.GLFW_KEY_KP_1
                : key - GLFW.GLFW_KEY_1;
        if (isOpen() && digit >= 0 && digit < tones.size()) {
            Item item = getCurrentItems().get(digit);
            close();
            item.action().run();
            return true;
        }
        return super.onKeyPressed(key, mods);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                              double elapsed) {
        super.renderSelf(pipeline, fonts, textures, elapsed);
        if (!isOpen()) {
            return;
        }
        Rect2f b = getBounds();
        for (int i = 0; i < tones.size(); i++) {
            double angle = i * 2.0 * Math.PI / tones.size();
            float x = b.x() + b.width() * 0.5f + (float) Math.sin(angle) * ICON_RADIUS;
            float y = b.y() + b.height() * 0.5f - (float) Math.cos(angle) * ICON_RADIUS;
            icon(pipeline, tones.get(i), x, y);
        }
    }

    private void icon(RenderPipeline2D pipeline, Tone tone, float x, float y) {
        float a = getAlpha();
        String c = ThemePalette.TEXT_PRIMARY;
        switch (tone) {
            case DIPLOMATIC -> {
                HudPaint.line(pipeline, x - 9, y - 6, x + 9, y - 6, 2, c, a);
                HudPaint.line(pipeline, x, y - 6, x, y + 8, 2, c, a);
                HudPaint.line(pipeline, x - 9, y - 6, x - 9, y + 1, 4, c, a);
                HudPaint.line(pipeline, x + 9, y - 6, x + 9, y + 1, 4, c, a);
            }
            case DIRECT -> {
                HudPaint.line(pipeline, x - 9, y, x + 9, y, 3, c, a);
                HudPaint.line(pipeline, x + 2, y - 7, x + 9, y, 3, c, a);
                HudPaint.line(pipeline, x + 2, y + 7, x + 9, y, 3, c, a);
            }
            case HUMOROUS -> {
                HudPaint.line(pipeline, x - 8, y, x, y + 7, 3, c, a);
                HudPaint.line(pipeline, x, y + 7, x + 8, y, 3, c, a);
                HudPaint.line(pipeline, x - 8, y, x + 8, y, 2, c, a);
            }
            case SKEPTICAL -> {
                HudPaint.line(pipeline, x - 8, y + 6, x + 8, y + 1, 3, c, a);
                HudPaint.line(pipeline, x - 8, y - 8, x - 2, y - 6, 2, c, a);
                HudPaint.line(pipeline, x + 2, y - 9, x + 8, y - 11, 2, c, a);
            }
        }
    }
}
