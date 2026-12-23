package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Gemeinsames Datenmodell von Dope-Sheet und Kurven-Editor ({@code #1233}, {@code #1234}): Zeitspuren mit
 * Keyframes. Jeder Keyframe trägt die Kontrollpunkte der kubischen Bezier-Kurve zum nachfolgenden Keyframe.
 */
public final class SceneTimeline {

    /** Art einer Spur. */
    public enum TrackKind {
        /** Charakter. */
        CHARACTER,
        /** Kamera. */
        CAMERA,
        /** Audio-Cue. */
        AUDIO,
        /** Licht. */
        LIGHT,
        /** Say-Segment. */
        SAY
    }

    /** Ein veränderlicher Keyframe. */
    public static final class Keyframe {
        private double time;
        private float value;
        // Linear, aber mit Griffen bei einem bzw. zwei Dritteln: so liegen sie nicht auf den Keyframes übereinander.
        private float x1 = 1.0f / 3.0f;
        private float y1 = 1.0f / 3.0f;
        private float x2 = 2.0f / 3.0f;
        private float y2 = 2.0f / 3.0f;

        private Keyframe(double time, float value) {
            this.time = time;
            this.value = value;
        }

        /**
         * Liefert die Zeit.
         *
         * @return Sekunden
         */
        public double time() {
            return time;
        }

        /**
         * Liefert den Wert.
         *
         * @return Wert
         */
        public float value() {
            return value;
        }

        /**
         * Liefert den ersten Kontrollpunkt, Zeitanteil.
         *
         * @return Wert in {@code [0, 1]}
         */
        public float x1() {
            return x1;
        }

        /**
         * Liefert den ersten Kontrollpunkt, Wertanteil.
         *
         * @return Anteil (darf überschwingen)
         */
        public float y1() {
            return y1;
        }

        /**
         * Liefert den zweiten Kontrollpunkt, Zeitanteil.
         *
         * @return Wert in {@code [0, 1]}
         */
        public float x2() {
            return x2;
        }

        /**
         * Liefert den zweiten Kontrollpunkt, Wertanteil.
         *
         * @return Anteil (darf überschwingen)
         */
        public float y2() {
            return y2;
        }

        /**
         * Setzt den Wert.
         *
         * @param newValue Wert
         */
        public void setValue(float newValue) {
            value = newValue;
        }

        /**
         * Setzt die Kurve zum nächsten Keyframe; die Zeitanteile werden auf {@code [0, 1]} geklemmt.
         *
         * @param p1x erster Punkt, Zeit
         * @param p1y erster Punkt, Wert
         * @param p2x zweiter Punkt, Zeit
         * @param p2y zweiter Punkt, Wert
         */
        public void setEase(float p1x, float p1y, float p2x, float p2y) {
            x1 = Math.clamp(p1x, 0.0f, 1.0f);
            y1 = p1y;
            x2 = Math.clamp(p2x, 0.0f, 1.0f);
            y2 = p2y;
        }
    }

    /** Eine Spur. Spuren ohne Eigenschaft (Audio, Say) werden nicht interpoliert. */
    public static final class Track {
        private final TrackKind kind;
        private final String target;
        private final String property;
        private final List<Keyframe> keys = new ArrayList<>();
        private boolean muted;
        private boolean solo;
        private boolean locked;

        private Track(TrackKind kind, String target, String property) {
            this.kind = kind;
            this.target = target;
            this.property = property;
        }

        /**
         * Liefert die Art.
         *
         * @return Art
         */
        public TrackKind kind() {
            return kind;
        }

        /**
         * Liefert das Zielobjekt.
         *
         * @return Name
         */
        public String target() {
            return target;
        }

        /**
         * Liefert die animierte Eigenschaft.
         *
         * @return {@code xpos}, {@code ypos}, {@code zoom}, {@code alpha}, {@code rotate} oder {@code null}
         */
        public String property() {
            return property;
        }

        /**
         * Liefert die Keyframes in Zeitreihenfolge.
         *
         * @return unveränderliche Sicht
         */
        public List<Keyframe> keys() {
            return Collections.unmodifiableList(keys);
        }

        /**
         * Fügt einen Keyframe mit linearer Kurve ein.
         *
         * @param time  Sekunden ({@code >= 0})
         * @param value Wert
         * @return Keyframe
         */
        public Keyframe add(double time, float value) {
            Keyframe key = new Keyframe(Math.max(0.0, time), value);
            keys.add(key);
            sort();
            return key;
        }

        /**
         * Prüft, ob die Spur stummgeschaltet ist ({@code #1269}).
         *
         * @return {@code true}, wenn stumm
         */
        public boolean isMuted() {
            return muted;
        }

        /**
         * Schaltet die Spur stumm.
         *
         * @param value neuer Zustand
         */
        public void setMuted(boolean value) {
            muted = value;
        }

        /**
         * Prüft, ob die Spur isoliert ist.
         *
         * @return {@code true} bei Solo
         */
        public boolean isSolo() {
            return solo;
        }

        /**
         * Isoliert die Spur.
         *
         * @param value neuer Zustand
         */
        public void setSolo(boolean value) {
            solo = value;
        }

        /**
         * Prüft, ob die Spur schreibgeschützt ist.
         *
         * @return {@code true}, wenn gesperrt
         */
        public boolean isLocked() {
            return locked;
        }

        /**
         * Sperrt die Spur gegen Zeitänderungen.
         *
         * @param value neuer Zustand
         */
        public void setLocked(boolean value) {
            locked = value;
        }

        void setTime(Keyframe key, double time) {
            if (locked) {
                return;
            }
            key.time = Math.max(0.0, time);
        }

        void sort() {
            keys.sort(Comparator.comparingDouble(Keyframe::time));
        }
    }

    private final List<Track> tracks = new ArrayList<>();

    private final List<Double> markers = new ArrayList<>();

    /** Erzeugt eine leere Zeitleiste. */
    public SceneTimeline() {
    }

    /**
     * Fügt eine Spur hinzu.
     *
     * @param kind     Art
     * @param target   Zielobjekt
     * @param property Eigenschaft oder {@code null}
     * @return Spur
     */
    public Track addTrack(TrackKind kind, String target, String property) {
        if (property != null && !SceneTimelineEvaluator.PROPERTIES.contains(property)) {
            throw new IllegalArgumentException("Unbekannte Eigenschaft " + property);
        }
        Track track = new Track(Objects.requireNonNull(kind, "kind"), Objects.requireNonNull(target, "target"),
                property);
        tracks.add(track);
        return track;
    }

    /**
     * Liefert die Spuren.
     *
     * @return unveränderliche Sicht
     */
    public List<Track> tracks() {
        return Collections.unmodifiableList(tracks);
    }

    /**
     * Setzt einen Marker als Fangpunkt ({@code #1268}).
     *
     * @param time Sekunden
     */
    public void addMarker(double time) {
        markers.add(Math.max(0.0, time));
    }

    /**
     * Liefert die Marker.
     *
     * @return Zeiten
     */
    public List<Double> markers() {
        return Collections.unmodifiableList(markers);
    }

    /**
     * Prüft, ob eine Spur wirkt: nicht stumm und, falls irgendeine Spur solo ist, selbst solo.
     *
     * @param track Spur
     * @return {@code true}, wenn hörbar bzw. sichtbar
     */
    public boolean isAudible(Track track) {
        return !track.muted && (track.solo || tracks.stream().noneMatch(t -> t.solo));
    }
}
