package de.swfdtf.graphics;

import java.util.List;
import java.util.Objects;

/**
 * Sync-Marker (z. B. Fußkontakte) eines zyklischen Clips ({@code #4829}).
 *
 * <p>Die <em>Markerphase</em> ist {@code Markerindex + Anteil bis zum nächsten Marker} im Bereich
 * {@code [0, markerCount)}; zwischen Markern wird linear in der Clipzeit abgebildet. Eine {@link Group} führt
 * mehrere Spuren mit gleicher Markerfolge über eine gemeinsame Phase: der Clip mit dem größten Gewicht gibt das
 * Tempo vor, alle anderen werden markerweise nachgeführt.</p>
 */
public final class SyncMarkerTrack {

    /**
     * Ein Marker.
     *
     * @param name Name (z. B. {@code "L"} / {@code "R"})
     * @param time Zeit in Sekunden innerhalb {@code [0, duration)}
     */
    public record Marker(String name, float time) {
    }

    private final float duration;
    private final List<Marker> markers;

    /**
     * Erzeugt eine Spur.
     *
     * @param duration Zyklusdauer in Sekunden
     * @param markers Marker, streng aufsteigend in {@code [0, duration)}
     * @throws IllegalArgumentException bei ungültigen Zeiten
     */
    public SyncMarkerTrack(float duration, List<Marker> markers) {
        this.duration = duration;
        this.markers = List.copyOf(markers);
        if (!(duration > 0f) || this.markers.isEmpty()) {
            throw new IllegalArgumentException("Dauer > 0 und mindestens ein Marker nötig");
        }
        float last = -1f;
        for (Marker m : this.markers) {
            Objects.requireNonNull(m.name(), "name");
            if (!(m.time() > last) || m.time() < 0f || m.time() >= duration) {
                throw new IllegalArgumentException("Markerzeiten müssen streng aufsteigend in [0, duration) liegen");
            }
            last = m.time();
        }
    }

    /**
     * Zyklusdauer.
     *
     * @return Sekunden
     */
    public float duration() {
        return duration;
    }

    /**
     * Anzahl der Marker.
     *
     * @return Marker
     */
    public int markerCount() {
        return markers.size();
    }

    /**
     * Rechnet eine Clipzeit in die Markerphase um.
     *
     * @param time Zeit in Sekunden (wird zyklisch gewickelt)
     * @return Phase in {@code [0, markerCount)}
     */
    public double phaseAt(double time) {
        double t = wrap(time, duration);
        int n = markers.size();
        int i = n - 1;
        while (i >= 0 && markers.get(i).time() > t) {
            i--;
        }
        if (i < 0) {
            i = n - 1;
            t += duration;
        }
        return wrap(i + (t - markers.get(i).time()) / segment(i), n);
    }

    /**
     * Rechnet eine Markerphase in die Clipzeit um.
     *
     * @param phase Phase (wird zyklisch gewickelt)
     * @return Zeit in {@code [0, duration)}
     */
    public double timeAt(double phase) {
        double p = wrap(phase, markers.size());
        int i = Math.min((int) p, markers.size() - 1);
        return wrap(markers.get(i).time() + (p - i) * segment(i), duration);
    }

    private double segment(int i) {
        return i + 1 < markers.size() ? markers.get(i + 1).time() - markers.get(i).time()
                : (double) duration - markers.get(i).time() + markers.get(0).time();
    }

    private static double wrap(double v, double length) {
        double r = v % length;
        return r < 0.0 ? r + length : r;
    }

    /** Sync-Gruppe mit gemeinsamer Phase (bezogen auf die Markerfolge der ersten Spur). Nicht thread-sicher. */
    public static final class Group {
        private final List<SyncMarkerTrack> tracks;
        private final int[] offsets;
        private double phase;
        private int leader;

        /**
         * Erzeugt eine Gruppe.
         *
         * @param tracks Spuren mit gleicher zyklischer Namensfolge der Marker
         * @throws IllegalArgumentException bei leerer Liste oder abweichender Markerfolge
         */
        public Group(List<SyncMarkerTrack> tracks) {
            this.tracks = List.copyOf(tracks);
            if (this.tracks.isEmpty()) {
                throw new IllegalArgumentException("Keine Spuren");
            }
            this.offsets = new int[this.tracks.size()];
            List<Marker> reference = this.tracks.get(0).markers;
            int n = reference.size();
            for (int t = 1; t < offsets.length; t++) {
                List<Marker> own = this.tracks.get(t).markers;
                int offset = 0;
                while (offset < n && !matches(reference, own, offset)) {
                    offset++;
                }
                if (offset == n) {
                    throw new IllegalArgumentException("Markerfolgen passen nicht zusammen");
                }
                offsets[t] = offset;
            }
        }

        private static boolean matches(List<Marker> reference, List<Marker> own, int offset) {
            if (own.size() != reference.size()) {
                return false;
            }
            for (int i = 0; i < own.size(); i++) {
                if (!own.get(i).name().equals(reference.get((i + offset) % reference.size()).name())) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Schreitet die gemeinsame Phase im Tempo des Führungsclips fort.
         *
         * @param dt Zeitschritt in Sekunden (≥ 0)
         * @param weights Blend-Gewicht je Spur
         */
        public void advance(double dt, float[] weights) {
            leader = 0;
            for (int i = 1; i < tracks.size(); i++) {
                if (weights[i] > weights[leader]) {
                    leader = i;
                }
            }
            SyncMarkerTrack lead = tracks.get(leader);
            int n = lead.markerCount();
            double time = lead.timeAt(phase - offsets[leader]);
            double step = wrap(lead.phaseAt(time + dt) - lead.phaseAt(time), n);
            phase = wrap(phase + step + n * Math.floor(dt / lead.duration), n);
        }

        /**
         * Gemeinsame Markerphase.
         *
         * @return Phase in {@code [0, markerCount)}
         */
        public double phase() {
            return phase;
        }

        /**
         * Aktueller Führungsclip.
         *
         * @return Spurindex
         */
        public int leader() {
            return leader;
        }

        /**
         * Phasengleiche Clipzeit einer Spur.
         *
         * @param track Spurindex
         * @return Zeit in Sekunden
         */
        public double time(int track) {
            return tracks.get(track).timeAt(phase - offsets[track]);
        }
    }
}
