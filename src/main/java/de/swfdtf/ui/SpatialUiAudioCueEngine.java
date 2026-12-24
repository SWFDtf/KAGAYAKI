package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.Objects;
import java.util.Random;

/**
 * Räumliche UI-Klänge ({@code #1938}): Panning aus der X-Position, Tonhöhe aus der Y-Position eines Widgets.
 */
public final class SpatialUiAudioCueEngine {

    /** Größtes Panning; Widgets im äußeren Zehntel des Bildschirms erreichen es. */
    public static final float MAX_PAN = 0.65f;
    private static final float SATURATION = 0.8f;
    private static final float PITCH_SPAN = 0.2f;

    /** Art der Bedienung. */
    public enum Kind {
        /** Zeiger oder Fokus erreicht ein Widget. */
        HOVER,
        /** Aktivierung. */
        CLICK,
        /** Scrollrad. */
        SCROLL,
        /** Reglerschritt. */
        TICK,
        /** Modaler Screen öffnet sich. */
        OPEN
    }

    /** Ausgabe, in der Laufzeit {@code AudioEngine::playUiCue}. */
    @FunctionalInterface
    public interface CueSink {
        /**
         * Spielt einen Klang.
         *
         * @param cue         Klangschlüssel
         * @param volume      Lautstärke
         * @param pan         Panning
         * @param pitch       Tonhöhenfaktor
         * @param duckGain    Absenkfaktor
         * @param duckSeconds Absenkdauer
         */
        void play(String cue, float volume, float pan, float pitch, float duckGain, double duckSeconds);
    }

    private final UiAudioThemeSheet theme;
    private final CueSink sink;
    private final float width;
    private final float height;
    private final Random jitter = new Random(1938L);

    /**
     * Erzeugt die Engine.
     *
     * @param theme  Rollen-Zuordnung
     * @param sink   Audioausgabe
     * @param width  logische Bildschirmbreite
     * @param height logische Bildschirmhöhe
     */
    public SpatialUiAudioCueEngine(UiAudioThemeSheet theme, CueSink sink, float width, float height) {
        this.theme = Objects.requireNonNull(theme, "theme");
        this.sink = Objects.requireNonNull(sink, "sink");
        if (!(width > 0.0f && height > 0.0f)) {
            throw new IllegalArgumentException("Bildschirmgröße muss positiv sein: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
    }

    /**
     * Panning für eine horizontale Position.
     *
     * @param x logische X-Koordinate
     * @return Panning in {@code [-0.65, 0.65]}
     */
    public float panFor(float x) {
        float normalized = x / width * 2.0f - 1.0f;
        return Math.clamp(normalized / SATURATION, -1.0f, 1.0f) * MAX_PAN;
    }

    /**
     * Tonhöhen-Abstufung für eine vertikale Position (oben höher).
     *
     * @param y logische Y-Koordinate
     * @return Faktor in {@code [0.9, 1.1]}
     */
    public float pitchFor(float y) {
        return 1.0f + (0.5f - Math.clamp(y / height, 0.0f, 1.0f)) * PITCH_SPAN;
    }

    /**
     * Spielt den Klang eines Widgets.
     *
     * @param node Widget
     * @param kind Bedienart
     */
    public void cue(UiNode node, Kind kind) {
        String role = kind == Kind.OPEN ? UiAudioThemeSheet.MODAL_OPEN : UiAudioThemeSheet.roleOf(node);
        UiAudioThemeSheet.Token token = theme.resolve(role);
        Rect2f bounds = node.getBounds();
        float pan = panFor(bounds.x() + bounds.width() * 0.5f);
        float pitch = pitchFor(bounds.y() + bounds.height() * 0.5f)
                * (1.0f + token.pitchJitter() * (jitter.nextFloat() * 2.0f - 1.0f));
        float volume = kind == Kind.HOVER || kind == Kind.SCROLL ? token.volume() * 0.5f : token.volume();
        float duck = kind == Kind.HOVER || kind == Kind.SCROLL ? 1.0f : token.duckGain();
        sink.play(token.cue(), volume, pan, pitch, duck, token.duckSeconds());
    }
}
