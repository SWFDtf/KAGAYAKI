package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Variable Tempo-Map mit Taktart-Wechseln pro Musiksegment ({@code #2029}).
 *
 * <p>Die Map besteht aus aufeinanderfolgenden Segmenten mit fester Taktart und einer linearen Tempo-Kurve
 * (BPM-Anfang → BPM-Ende über die Segmentlänge; gleiche Werte ergeben ein konstantes Tempo, ungleiche ein
 * Accelerando bzw. Ritardando). Tempo-Angaben sind Viertelnoten pro Minute (MIDI-Konvention). Ein Schlag
 * ({@code beat}) ist die Notenwert-Einheit des Nenners der Taktart, ein 7/8-Takt hat also sieben Achtelschläge.
 * Nach dem letzten Segment läuft die Map mit dessen End-Tempo und -Taktart unbegrenzt weiter.</p>
 *
 * <p>Die Zeit-Beat-Abbildung ist geschlossen analytisch (Integral von {@code 60 / bpm(q)}), es gibt keine
 * aufsummierten Rundungsfehler. Sample-Positionen werden auf das nächste ganze Sample gerundet.</p>
 */
public final class TempoMap {

    /** Toleranz gegen Gleitkomma-Rauschen beim Abrunden von Beat-Positionen. */
    private static final double EPS = 1.0e-9;

    /**
     * Taktart.
     *
     * @param numerator   Anzahl der Schläge pro Takt (Zähler)
     * @param denominator Notenwert eines Schlags (Nenner, Zweierpotenz)
     */
    public record TimeSignature(int numerator, int denominator) {

        /**
         * Validiert die Taktart.
         */
        public TimeSignature {
            if (numerator < 1) {
                throw new IllegalArgumentException("numerator must be >= 1");
            }
            if (denominator < 1 || Integer.bitCount(denominator) != 1) {
                throw new IllegalArgumentException("denominator must be a power of two");
            }
        }

        /**
         * Länge eines Schlags in Viertelnoten.
         *
         * @return Viertelnoten pro Schlag
         */
        public double beatQuarters() {
            return 4.0 / denominator;
        }

        /**
         * Länge eines Takts in Viertelnoten.
         *
         * @return Viertelnoten pro Takt
         */
        public double barQuarters() {
            return numerator * 4.0 / denominator;
        }
    }

    /** Art eines Raster-Ereignisses. */
    public enum GridKind {
        /** Taktanfang ({@code on_bar}). */
        BAR,
        /** Schlag ({@code on_beat}). */
        BEAT
    }

    /**
     * Raster-Ereignis (Takt oder Schlag) an einer exakten Sample-Position.
     *
     * @param kind      Takt oder Schlag
     * @param index     Takt- bzw. Schlagindex (0-basiert, global)
     * @param frame     Sample-Position relativ zum Raster-Ursprung
     * @param signature Taktart an dieser Stelle
     */
    public record GridEvent(GridKind kind, long index, long frame, TimeSignature signature) {
    }

    /** Ein Segment der Map. */
    private static final class Segment {
        private final long startBar;
        private final long bars;
        private final long startBeat;
        private final TimeSignature signature;
        private final double bpmStart;
        private final double bpmEnd;
        private final double startQuarter;
        private final double lengthQuarters;
        private final double startSeconds;
        private final double durationSeconds;
        private final double slope;

        Segment(long startBar, long bars, long startBeat, TimeSignature signature, double bpmStart, double bpmEnd,
                double startQuarter, double startSeconds) {
            this.startBar = startBar;
            this.bars = bars;
            this.startBeat = startBeat;
            this.signature = signature;
            this.bpmStart = bpmStart;
            this.bpmEnd = bpmEnd;
            this.startQuarter = startQuarter;
            this.lengthQuarters = bars * signature.barQuarters();
            this.startSeconds = startSeconds;
            this.slope = bpmStart == bpmEnd ? 0.0 : (bpmEnd - bpmStart) / lengthQuarters;
            this.durationSeconds = secondsInto(lengthQuarters);
        }

        double secondsInto(double quarters) {
            if (slope == 0.0) {
                return 60.0 * quarters / bpmStart;
            }
            return 60.0 / slope * Math.log1p(slope * quarters / bpmStart);
        }

        double quartersAfter(double seconds) {
            if (slope == 0.0) {
                return seconds * bpmStart / 60.0;
            }
            return bpmStart * Math.expm1(slope * seconds / 60.0) / slope;
        }
    }

    /** Baut eine {@link TempoMap}. */
    public static final class Builder {
        private final List<long[]> barCounts = new ArrayList<>();
        private final List<TimeSignature> signatures = new ArrayList<>();
        private final List<double[]> tempos = new ArrayList<>();

        private Builder() {
        }

        /**
         * Hängt ein Segment mit konstantem Tempo an.
         *
         * @param bars      Anzahl Takte (&gt;= 1)
         * @param signature Taktart
         * @param bpm       Tempo in Viertelnoten pro Minute
         * @return dieser Builder
         */
        public Builder segment(int bars, TimeSignature signature, double bpm) {
            return segment(bars, signature, bpm, bpm);
        }

        /**
         * Hängt ein Segment mit linearer Tempo-Kurve (Accelerando/Ritardando) an.
         *
         * @param bars      Anzahl Takte (&gt;= 1)
         * @param signature Taktart
         * @param bpmStart  Tempo am Segmentanfang in Viertelnoten pro Minute
         * @param bpmEnd    Tempo am Segmentende in Viertelnoten pro Minute
         * @return dieser Builder
         */
        public Builder segment(int bars, TimeSignature signature, double bpmStart, double bpmEnd) {
            if (bars < 1) {
                throw new IllegalArgumentException("bars must be >= 1");
            }
            Objects.requireNonNull(signature, "signature must not be null");
            if (!(bpmStart > 0.0) || !(bpmEnd > 0.0) || !Double.isFinite(bpmStart) || !Double.isFinite(bpmEnd)) {
                throw new IllegalArgumentException("bpm must be finite and > 0");
            }
            barCounts.add(new long[] {bars});
            signatures.add(signature);
            tempos.add(new double[] {bpmStart, bpmEnd});
            return this;
        }

        /**
         * Baut die Map.
         *
         * @return unveränderliche Tempo-Map
         * @throws IllegalStateException wenn kein Segment vorhanden ist
         */
        public TempoMap build() {
            if (signatures.isEmpty()) {
                throw new IllegalStateException("at least one segment required");
            }
            List<Segment> out = new ArrayList<>();
            long bar = 0;
            long beat = 0;
            double quarter = 0.0;
            double seconds = 0.0;
            for (int i = 0; i < signatures.size(); i++) {
                Segment s = new Segment(bar, barCounts.get(i)[0], beat, signatures.get(i),
                        tempos.get(i)[0], tempos.get(i)[1], quarter, seconds);
                out.add(s);
                bar += s.bars;
                beat += s.bars * s.signature.numerator();
                quarter += s.lengthQuarters;
                seconds += s.durationSeconds;
            }
            return new TempoMap(out);
        }
    }

    private final List<Segment> segments;

    private TempoMap(List<Segment> segments) {
        this.segments = List.copyOf(segments);
    }

    /**
     * Startet einen Builder.
     *
     * @return neuer Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Konstantes Tempo in einer Taktart, unbegrenzt fortlaufend.
     *
     * @param signature Taktart
     * @param bpm       Tempo in Viertelnoten pro Minute
     * @return Tempo-Map
     */
    public static TempoMap constant(TimeSignature signature, double bpm) {
        return builder().segment(1, signature, bpm).build();
    }

    private Segment segmentAtQuarter(double quarter) {
        Segment found = segments.get(0);
        for (Segment s : segments) {
            if (s.startQuarter <= quarter) {
                found = s;
            } else {
                break;
            }
        }
        return found;
    }

    private Segment segmentAtBar(long bar) {
        Segment found = segments.get(0);
        for (Segment s : segments) {
            if (s.startBar <= bar) {
                found = s;
            } else {
                break;
            }
        }
        return found;
    }

    private Segment segmentAtBeat(long beat) {
        Segment found = segments.get(0);
        for (Segment s : segments) {
            if (s.startBeat <= beat) {
                found = s;
            } else {
                break;
            }
        }
        return found;
    }

    private Segment segmentAtSeconds(double seconds) {
        Segment found = segments.get(0);
        for (Segment s : segments) {
            if (s.startSeconds <= seconds) {
                found = s;
            } else {
                break;
            }
        }
        return found;
    }

    private boolean isLast(Segment s) {
        return s == segments.get(segments.size() - 1);
    }

    /**
     * Zeit in Sekunden an einer Viertelnoten-Position.
     *
     * @param quarter Position in Viertelnoten (&gt;= 0)
     * @return Sekunden seit Raster-Ursprung
     */
    public double secondsAtQuarter(double quarter) {
        double q = Math.max(0.0, quarter);
        Segment s = segmentAtQuarter(q);
        double x = q - s.startQuarter;
        if (isLast(s) && x > s.lengthQuarters) {
            return s.startSeconds + s.durationSeconds + 60.0 * (x - s.lengthQuarters) / s.bpmEnd;
        }
        return s.startSeconds + s.secondsInto(x);
    }

    /**
     * Viertelnoten-Position zu einer Zeit.
     *
     * @param seconds Sekunden seit Raster-Ursprung (&gt;= 0)
     * @return Position in Viertelnoten
     */
    public double quarterAtSeconds(double seconds) {
        double t = Math.max(0.0, seconds);
        Segment s = segmentAtSeconds(t);
        double local = t - s.startSeconds;
        if (isLast(s) && local > s.durationSeconds) {
            return s.startQuarter + s.lengthQuarters + (local - s.durationSeconds) * s.bpmEnd / 60.0;
        }
        return s.startQuarter + s.quartersAfter(local);
    }

    /**
     * Momentanes Tempo.
     *
     * @param seconds Sekunden seit Raster-Ursprung
     * @return Tempo in Viertelnoten pro Minute
     */
    public double bpmAtSeconds(double seconds) {
        double q = quarterAtSeconds(seconds);
        Segment s = segmentAtQuarter(q);
        double x = Math.min(q - s.startQuarter, s.lengthQuarters);
        return s.bpmStart + s.slope * x;
    }

    /**
     * Taktart eines Takts.
     *
     * @param bar Taktindex (0-basiert)
     * @return Taktart
     */
    public TimeSignature signatureAtBar(long bar) {
        return segmentAtBar(Math.max(0, bar)).signature;
    }

    private double barQuarter(long bar) {
        Segment s = segmentAtBar(bar);
        return s.startQuarter + (bar - s.startBar) * s.signature.barQuarters();
    }

    private double beatQuarter(long beat) {
        Segment s = segmentAtBeat(beat);
        return s.startQuarter + (beat - s.startBeat) * s.signature.beatQuarters();
    }

    /**
     * Zeit eines Taktanfangs.
     *
     * @param bar Taktindex (0-basiert)
     * @return Sekunden seit Raster-Ursprung
     */
    public double barSeconds(long bar) {
        return secondsAtQuarter(barQuarter(Math.max(0, bar)));
    }

    /**
     * Zeit eines Schlags.
     *
     * @param beat globaler Schlagindex (0-basiert)
     * @return Sekunden seit Raster-Ursprung
     */
    public double beatSeconds(long beat) {
        return secondsAtQuarter(beatQuarter(Math.max(0, beat)));
    }

    /**
     * Sample-Position eines Taktanfangs.
     *
     * @param bar        Taktindex (0-basiert)
     * @param sampleRate Abtastrate in Hz
     * @return auf ganze Samples gerundete Position
     */
    public long barFrame(long bar, int sampleRate) {
        return Math.round(barSeconds(bar) * sampleRate);
    }

    /**
     * Sample-Position eines Schlags.
     *
     * @param beat       globaler Schlagindex (0-basiert)
     * @param sampleRate Abtastrate in Hz
     * @return auf ganze Samples gerundete Position
     */
    public long beatFrame(long beat, int sampleRate) {
        return Math.round(beatSeconds(beat) * sampleRate);
    }

    /**
     * Erster Takt, dessen Anfang bei oder nach {@code frame} liegt.
     *
     * @param frame      Sample-Position relativ zum Raster-Ursprung
     * @param sampleRate Abtastrate in Hz
     * @return Taktindex
     */
    public long firstBarAtOrAfter(long frame, int sampleRate) {
        long target = Math.max(0, frame);
        double q = quarterAtSeconds((double) target / sampleRate);
        Segment s = segmentAtQuarter(q);
        double bars = (q - s.startQuarter) / s.signature.barQuarters();
        long k = Math.max(0, s.startBar + (long) Math.floor(bars + EPS) - 1);
        while (k > 0 && barFrame(k - 1, sampleRate) >= target) {
            k--;
        }
        while (barFrame(k, sampleRate) < target) {
            k++;
        }
        return k;
    }

    /**
     * Erster Schlag, dessen Position bei oder nach {@code frame} liegt.
     *
     * @param frame      Sample-Position relativ zum Raster-Ursprung
     * @param sampleRate Abtastrate in Hz
     * @return globaler Schlagindex
     */
    public long firstBeatAtOrAfter(long frame, int sampleRate) {
        long target = Math.max(0, frame);
        double q = quarterAtSeconds((double) target / sampleRate);
        Segment s = segmentAtQuarter(q);
        double beats = (q - s.startQuarter) / s.signature.beatQuarters();
        long k = Math.max(0, s.startBeat + (long) Math.floor(beats + EPS) - 1);
        while (k > 0 && beatFrame(k - 1, sampleRate) >= target) {
            k--;
        }
        while (beatFrame(k, sampleRate) < target) {
            k++;
        }
        return k;
    }

    /**
     * Alle {@code on_bar}-Ereignisse im Bereich {@code [fromFrame, toFrame)}.
     *
     * @param fromFrame  erster Frame (inklusive)
     * @param toFrame    letzter Frame (exklusive)
     * @param sampleRate Abtastrate in Hz
     * @return Takt-Ereignisse in aufsteigender Reihenfolge
     */
    public List<GridEvent> barEvents(long fromFrame, long toFrame, int sampleRate) {
        List<GridEvent> out = new ArrayList<>();
        for (long k = firstBarAtOrAfter(fromFrame, sampleRate); ; k++) {
            long f = barFrame(k, sampleRate);
            if (f >= toFrame) {
                break;
            }
            out.add(new GridEvent(GridKind.BAR, k, f, signatureAtBar(k)));
        }
        return out;
    }

    /**
     * Alle {@code on_beat}-Ereignisse im Bereich {@code [fromFrame, toFrame)}.
     *
     * @param fromFrame  erster Frame (inklusive)
     * @param toFrame    letzter Frame (exklusive)
     * @param sampleRate Abtastrate in Hz
     * @return Schlag-Ereignisse in aufsteigender Reihenfolge
     */
    public List<GridEvent> beatEvents(long fromFrame, long toFrame, int sampleRate) {
        List<GridEvent> out = new ArrayList<>();
        for (long k = firstBeatAtOrAfter(fromFrame, sampleRate); ; k++) {
            long f = beatFrame(k, sampleRate);
            if (f >= toFrame) {
                break;
            }
            out.add(new GridEvent(GridKind.BEAT, k, f, segmentAtBeat(k).signature));
        }
        return out;
    }

    /**
     * Gesamtdauer der definierten Segmente (ohne unbegrenzten Auslauf).
     *
     * @return Sekunden
     */
    public double definedDurationSeconds() {
        Segment last = segments.get(segments.size() - 1);
        return last.startSeconds + last.durationSeconds;
    }

    /**
     * Anzahl der definierten Takte (ohne unbegrenzten Auslauf).
     *
     * @return Taktanzahl
     */
    public long definedBars() {
        Segment last = segments.get(segments.size() - 1);
        return last.startBar + last.bars;
    }
}
