package de.swfdtf.narrative;

import de.swfdtf.math.Easing;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Kompilierte, frame-diskrete Timeline eines {@code @stage}-Regieblocks ({@code #4225}).
 *
 * <p>Spuren: {@code cam} ({@code [px, py, pz, tx, ty, tz, fov]}), {@code pose:<akteur>}
 * ({@code [px, py, pz, rx, ry, rz, sx, sy, sz]}, Rotation in Grad) und {@code light:<name>}
 * ({@code [r, g, b, intensity]}). Jede Spur besteht aus {@link Segment}s mit ganzzahligen Start-/End-Frames. Beim
 * Abtasten gewinnt das zuletzt begonnene Segment; innerhalb wird mit {@link Easing} interpoliert, ab dem End-Frame
 * gilt der Zielwert <em>exakt</em> (Keyframes treffen frame-genau und bitgenau).</p>
 */
public final class StageTimeline {

    /** Spurname der Kamera. */
    public static final String CAMERA = "cam";
    /** Präfix der Posen-Spuren. */
    public static final String POSE_PREFIX = "pose:";
    /** Präfix der Licht-Spuren. */
    public static final String LIGHT_PREFIX = "light:";

    /**
     * Interpolationssegment einer Spur.
     *
     * @param startFrame erster Frame (inklusive)
     * @param endFrame   Frame, ab dem {@code to} exakt gilt ({@code == startFrame} für Sprünge)
     * @param from       Startwerte
     * @param to         Zielwerte
     * @param ease       Easing-Kurve
     */
    public record Segment(int startFrame, int endFrame, float[] from, float[] to, Easing.EaseType ease) {
        /** Prüft und kopiert die Komponenten. */
        public Segment {
            if (startFrame < 0 || endFrame < startFrame) {
                throw new IllegalArgumentException("ungültiges Segment " + startFrame + ".." + endFrame);
            }
            from = from.clone();
            to = to.clone();
            if (from.length != to.length) {
                throw new IllegalArgumentException("Kanalanzahl verschieden");
            }
            Objects.requireNonNull(ease, "ease");
        }

        /**
         * Liefert eine Kopie der Startwerte.
         *
         * @return Startwerte
         */
        @Override
        public float[] from() {
            return from.clone();
        }

        /**
         * Liefert eine Kopie der Zielwerte.
         *
         * @return Zielwerte
         */
        @Override
        public float[] to() {
            return to.clone();
        }

        void sample(int frame, float[] out) {
            if (frame >= endFrame) {
                System.arraycopy(to, 0, out, 0, to.length);
                return;
            }
            float t = Easing.evaluate(ease, (frame - startFrame) / (float) (endFrame - startFrame));
            for (int i = 0; i < to.length; i++) {
                out[i] = from[i] + (to[i] - from[i]) * t;
            }
        }
    }

    private final String name;
    private final int fps;
    private final int totalFrames;
    private final Map<String, List<Segment>> tracks;

    StageTimeline(String name, int fps, int totalFrames, Map<String, List<Segment>> tracks) {
        this.name = name;
        this.fps = fps;
        this.totalFrames = totalFrames;
        Map<String, List<Segment>> copy = new LinkedHashMap<>();
        tracks.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        this.tracks = Collections.unmodifiableMap(copy);
    }

    /**
     * Liefert den Namen des Regieblocks.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert die feste Bildrate.
     *
     * @return Frames pro Sekunde
     */
    public int fps() {
        return fps;
    }

    /**
     * Liefert die Länge der Timeline (letzter Keyframe bzw. letztes {@code wait}).
     *
     * @return Anzahl Frames
     */
    public int totalFrames() {
        return totalFrames;
    }

    /**
     * Liefert alle Spuren.
     *
     * @return Spurname → Segmente in Startreihenfolge
     */
    public Map<String, List<Segment>> tracks() {
        return tracks;
    }

    /**
     * Liefert die Kanalanzahl einer Spur.
     *
     * @param track Spurname
     * @return Kanalanzahl
     */
    public static int channels(String track) {
        if (CAMERA.equals(track)) {
            return 7;
        }
        if (track.startsWith(POSE_PREFIX)) {
            return 9;
        }
        if (track.startsWith(LIGHT_PREFIX)) {
            return 4;
        }
        throw new IllegalArgumentException("unbekannte Spur: " + track);
    }

    /**
     * Liefert die Ausgangswerte einer Spur vor ihrem ersten Segment.
     *
     * @param track Spurname
     * @return neue Kopie der Standardwerte
     */
    public static float[] defaultValues(String track) {
        if (CAMERA.equals(track)) {
            return new float[] {0f, 0f, 10f, 0f, 0f, 0f, 60f};
        }
        if (track.startsWith(POSE_PREFIX)) {
            return new float[] {0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f};
        }
        if (track.startsWith(LIGHT_PREFIX)) {
            return new float[] {1f, 1f, 1f, 1f};
        }
        throw new IllegalArgumentException("unbekannte Spur: " + track);
    }

    /**
     * Tastet eine Spur an einem ganzzahligen Frame ab.
     *
     * @param track Spurname
     * @param frame Frame ({@code ≥ 0})
     * @param out   Zielpuffer mit {@link #channels(String)} Einträgen
     * @return {@code out}
     */
    public float[] sample(String track, int frame, float[] out) {
        List<Segment> segments = tracks.get(track);
        Segment active = null;
        if (segments != null) {
            for (Segment s : segments) {
                if (s.startFrame() <= frame) {
                    active = s;
                } else {
                    break;
                }
            }
        }
        if (active == null) {
            float[] def = defaultValues(track);
            System.arraycopy(def, 0, out, 0, def.length);
        } else {
            active.sample(frame, out);
        }
        return out;
    }
}
