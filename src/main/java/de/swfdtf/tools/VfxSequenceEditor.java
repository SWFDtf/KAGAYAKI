package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Deterministische Zeitleiste zur Orchestrierung mehrstufiger VFX-Sequenzen ({@code #4957}).
 *
 * <p>Koordiniert Emitter, Lichter, Kamera-Shakes und Sounds auf einer gemeinsamen Frame-Zeitachse. Alle Komponenten
 * werden bei {@link #advanceToFrame(int)} exakt an ihrem gesetzten Start-Frame ausgelöst.</p>
 */
public final class VfxSequenceEditor {

    /**
     * Komponententyp innerhalb einer Effektsequenz.
     */
    public enum TrackType {
        /** Partikel-Emitter. */
        EMITTER,
        /** Dynamisches Punkt- oder Flächenlicht. */
        LIGHT,
        /** Kamera-Impuls bzw. Shake. */
        CAMERA_SHAKE,
        /** Sound-Effekt. */
        SOUND
    }

    /**
     * Einzelner Sequenz-Cue auf der Frame-Zeitleiste.
     *
     * @param id eindeutige Cue-ID
     * @param type Komponententyp
     * @param startFrame Start-Frame (&ge; 0)
     * @param durationFrames Dauer in Frames (&ge; 1)
     * @param intensity Stärke bzw. Lautstärke (&ge; 0)
     */
    public record Cue(String id, TrackType type, int startFrame, int durationFrames, float intensity) {
        /**
         * Validiert Felder und Zeitbereich.
         *
         * @param id Cue-ID
         * @param type Komponententyp
         * @param startFrame Start-Frame
         * @param durationFrames Dauer in Frames
         * @param intensity Stärke
         */
        public Cue {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(type, "type");
            if (id.isBlank() || startFrame < 0 || durationFrames < 1 || !(intensity >= 0f)) {
                throw new IllegalArgumentException("Ungültiger Sequenz-Cue");
            }
        }

        /**
         * Liefert den exklusiven End-Frame.
         *
         * @return {@code startFrame + durationFrames}
         */
        public int endFrame() {
            return startFrame + durationFrames;
        }
    }

    private final int frameRate;
    private final List<Cue> cues = new ArrayList<>();
    private int currentFrame = -1;

    /**
     * Erzeugt eine neue Sequenz-Zeitleiste.
     *
     * @param frameRate Bildrate in Frames pro Sekunde (&gt; 0)
     */
    public VfxSequenceEditor(int frameRate) {
        if (frameRate < 1) {
            throw new IllegalArgumentException("frameRate muss >= 1 sein");
        }
        this.frameRate = frameRate;
    }

    /**
     * Fügt einen Cue zur Sequenz hinzu und hält die Start-Frame-Ordnung stabil.
     *
     * @param cue hinzuzufügender Cue
     * @return {@code this}
     */
    public VfxSequenceEditor addCue(Cue cue) {
        Objects.requireNonNull(cue, "cue");
        cues.add(cue);
        cues.sort(Comparator.comparingInt(Cue::startFrame).thenComparing(Cue::id));
        return this;
    }

    /**
     * Setzt die Wiedergabe vor Frame 0 zurück.
     */
    public void reset() {
        currentFrame = -1;
    }

    /**
     * Schreitet exakt bis {@code targetFrame} fort und liefert alle neu ausgelösten Cues.
     *
     * @param targetFrame Ziel-Frame (&ge; {@link #currentFrame()})
     * @return neu gestartete Cues in Startreihenfolge
     */
    public List<Cue> advanceToFrame(int targetFrame) {
        if (targetFrame < currentFrame) {
            throw new IllegalArgumentException("Rückwärtsspringen erfordert reset()");
        }
        List<Cue> triggered = new ArrayList<>();
        for (Cue cue : cues) {
            if (cue.startFrame() > currentFrame && cue.startFrame() <= targetFrame) {
                triggered.add(cue);
            }
        }
        currentFrame = targetFrame;
        return triggered;
    }

    /**
     * Liefert alle Cues, die an {@code frame} aktiv sind ({@code start <= frame < end}).
     *
     * @param frame Frame-Index
     * @return aktive Cues
     */
    public List<Cue> activeAtFrame(int frame) {
        List<Cue> active = new ArrayList<>();
        for (Cue cue : cues) {
            if (frame >= cue.startFrame() && frame < cue.endFrame()) {
                active.add(cue);
            }
        }
        return active;
    }

    /**
     * Liefert den zuletzt erreichten Frame-Index ({@code -1} vor Start).
     *
     * @return Frame-Index
     */
    public int currentFrame() {
        return currentFrame;
    }

    /**
     * Liefert die konfigurierte Frame-Rate.
     *
     * @return Frames pro Sekunde
     */
    public int frameRate() {
        return frameRate;
    }

    /**
     * Liefert alle Cues unveränderlich.
     *
     * @return Cue-Liste
     */
    public List<Cue> cues() {
        return Collections.unmodifiableList(cues);
    }
}
