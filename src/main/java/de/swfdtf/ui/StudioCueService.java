package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptDebugger;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Optionale Töne und Randblitze für Studio-Ereignisse ({@code #1363}). Ton und visueller Cue sind getrennt
 * abschaltbar; bei deaktiviertem Audio wird der Tonausgang nie aufgerufen.
 */
public final class StudioCueService {

    /** Ereignis. */
    public enum Event {
        /** Build abgeschlossen. */
        BUILD_FINISHED,
        /** Linter-Fehler. */
        LINT_ERROR,
        /** Breakpoint erreicht. */
        BREAKPOINT_HIT
    }

    /**
     * Visueller Cue eines Ereignisses.
     *
     * @param colorHex Randfarbe
     * @param seconds  Dauer; {@code 0} schaltet den Blitz ab
     */
    public record VisualCue(String colorHex, double seconds) {
        /** Prüft die Werte. */
        public VisualCue {
            Objects.requireNonNull(colorHex, "colorHex");
            if (!(seconds >= 0.0)) {
                throw new IllegalArgumentException("Dauer darf nicht negativ sein");
            }
        }
    }

    private static final float BORDER = 6.0f;

    private final Consumer<Event> sound;
    private final Map<Event, VisualCue> cues = new EnumMap<>(Event.class);
    private final Flash overlay = new Flash();
    private boolean audioEnabled;
    private boolean reduceMotion;
    private VisualCue active;
    private double elapsed;

    /**
     * Erzeugt den Dienst; Audio ist zunächst aus.
     *
     * @param sound Tonausgang
     */
    public StudioCueService(Consumer<Event> sound) {
        this.sound = Objects.requireNonNull(sound, "sound");
        cues.put(Event.BUILD_FINISHED, new VisualCue(ThemePalette.SUCCESS, 0.6));
        cues.put(Event.LINT_ERROR, new VisualCue(ThemePalette.ERROR, 0.6));
        cues.put(Event.BREAKPOINT_HIT, new VisualCue(ThemePalette.ACTIVE_SELECTED, 0.8));
    }

    /**
     * Tonausgang über die Engine: kurzer, leiser Sinuston je Ereignis.
     *
     * @param audio Audio-Engine
     * @return Ausgang für den Konstruktor
     */
    public static Consumer<Event> toneSink(AudioEngine audio) {
        int rate = 22_050;
        for (Event event : Event.values()) {
            float[] samples = new float[rate / 10];
            short[] pcm = new short[samples.length];
            double frequency = 440.0 * (1 + event.ordinal() * 0.25);
            for (int i = 0; i < samples.length; i++) {
                samples[i] = (float) (0.15 * Math.sin(2 * Math.PI * frequency * i / rate)
                        * Math.sin(Math.PI * i / samples.length));
                pcm[i] = (short) (samples[i] * Short.MAX_VALUE);
            }
            audio.registerInMemoryAudio(key(event),
                    new AudioDecoder.DecodedAudio(samples, pcm, 1, rate, samples.length / (double) rate));
        }
        return event -> audio.play("sound", key(event), false, 0.0, 1.0);
    }

    private static String key(Event event) {
        return "studio-cue:" + event.ordinal();
    }

    /**
     * Schaltet die Töne.
     *
     * @param enabled {@code true} für Ton
     */
    public void setAudioEnabled(boolean enabled) {
        audioEnabled = enabled;
    }

    /**
     * Bewegung reduzieren: ruhiger Rahmen ohne Ausblenden.
     *
     * @param reduce {@code true} zum Reduzieren
     */
    public void setReduceMotion(boolean reduce) {
        reduceMotion = reduce;
    }

    /**
     * Konfiguriert den visuellen Cue eines Ereignisses.
     *
     * @param event Ereignis
     * @param cue   Cue
     */
    public void configure(Event event, VisualCue cue) {
        cues.put(event, Objects.requireNonNull(cue, "cue"));
    }

    /**
     * Meldet ein Ereignis.
     *
     * @param event Ereignis
     */
    public void signal(Event event) {
        if (audioEnabled) {
            sound.accept(event);
        }
        VisualCue cue = cues.get(event);
        if (cue.seconds() > 0.0) {
            active = cue;
            elapsed = 0.0;
        }
    }

    /**
     * Verbindet die Breakpoint-Treffer des Debuggers.
     *
     * @param debugger Debugger
     */
    public void attach(ScriptDebugger debugger) {
        debugger.addStopListener(() -> {
            if (debugger.getLastHitBreakpoint().isPresent()) {
                signal(Event.BREAKPOINT_HIT);
            }
        });
    }

    /**
     * Liefert den gerade sichtbaren Cue.
     *
     * @return Cue oder {@code null}
     */
    public VisualCue activeCue() {
        return active;
    }

    /**
     * Liefert das Overlay, das den Randblitz zeichnet.
     *
     * @return Widget, das die ganze Fläche bedecken soll
     */
    public UiNode overlay() {
        return overlay;
    }

    private final class Flash extends UiNode {
        @Override
        public void update(double dt) {
            super.update(dt);
            if (active != null) {
                elapsed += dt;
                if (elapsed >= active.seconds()) {
                    active = null;
                }
            }
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (active == null) {
                return;
            }
            Rect2f b = getBounds();
            float alpha = reduceMotion ? 1.0f : (float) Math.max(0.0, 1.0 - elapsed / active.seconds());
            String color = active.colorHex();
            UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), BORDER, color, alpha);
            UiRenderSupport.drawRect(pipeline, b.x(), b.y() + b.height() - BORDER, b.width(), BORDER, color, alpha);
            UiRenderSupport.drawRect(pipeline, b.x(), b.y(), BORDER, b.height(), color, alpha);
            UiRenderSupport.drawRect(pipeline, b.x() + b.width() - BORDER, b.y(), BORDER, b.height(), color, alpha);
        }
    }
}
