package de.swfdtf.audio;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Takt- und beat-quantisierter horizontaler Transition-Scheduler für Musiksegmente ({@code #2028}).
 *
 * <p>Ein Wechselwunsch rastet auf das Raster des aktuell spielenden Segments ({@link TempoMap}) ein:
 * {@code NEXT_BEAT}, {@code NEXT_BAR}, {@code NEXT_MARKER} oder {@code IMMEDIATE_CROSSFADE}. Der Umschaltpunkt
 * ({@code switchFrame}) ist exakt die Sample-Position der Raster-Linie (Phase 0 des Rasters, Toleranz 0 Samples),
 * nie ein interpolierter oder gepufferter Wert.</p>
 *
 * <p>Entry-/Exit-Cues: Das Ziel-Segment hat einen Auftakt ({@code entryCueFrames}, Vorlauf vor seinem ersten
 * Taktschlag). Seine Audiodaten beginnen {@code entryCueFrames} vor dem Umschaltpunkt, sein erster Taktschlag
 * liegt exakt auf dem Umschaltpunkt; deshalb wird nur eine Raster-Linie gewählt, deren Vorlauf nicht in der
 * Vergangenheit liegt. Das aktuelle Segment kann {@code exitWindows} deklarieren (musikalisch erlaubte
 * Ausstiegsbereiche); Raster-Linien außerhalb werden übersprungen. Marker und Fenster sind in Frames relativ
 * zum Raster-Ursprung des jeweiligen Segments angegeben. "Next" meint die erste passende Linie bei oder nach
 * dem Anforderungs-Frame. {@code IMMEDIATE_CROSSFADE} ignoriert Raster, Auftakt und Fenster.</p>
 */
public final class MusicTransitionScheduler {

    /** Sicherheitsgrenze für die Rastersuche (Fenster ohne Treffer). */
    private static final int MAX_SEARCH_STEPS = 1_000_000;

    /** Quantisierungsmodus eines Wechsels. */
    public enum Quantize {
        /** Nächster Schlag. */
        NEXT_BEAT,
        /** Nächster Taktanfang. */
        NEXT_BAR,
        /** Nächster deklarierter Marker. */
        NEXT_MARKER,
        /** Sofortiger Crossfade ohne Raster. */
        IMMEDIATE_CROSSFADE
    }

    /**
     * Erlaubter Ausstiegsbereich eines Segments.
     *
     * @param startFrame erster erlaubter Frame (relativ zum Raster-Ursprung)
     * @param endFrame   letzter erlaubter Frame (inklusive)
     */
    public record ExitWindow(long startFrame, long endFrame) {

        /**
         * Validiert das Fenster.
         */
        public ExitWindow {
            if (endFrame < startFrame) {
                throw new IllegalArgumentException("endFrame must be >= startFrame");
            }
        }
    }

    /**
     * Musiksegment mit Raster und Cues.
     *
     * @param id              Segmentname
     * @param tempoMap        Tempo- und Taktart-Raster (Ursprung = erster Taktschlag)
     * @param entryCueFrames  Auftakt-Vorlauf in Frames vor dem Raster-Ursprung (&gt;= 0)
     * @param markerFrames    Marker in Frames relativ zum Raster-Ursprung
     * @param exitWindows     erlaubte Ausstiegsbereiche (leer = überall erlaubt)
     */
    public record MusicSegment(String id, TempoMap tempoMap, long entryCueFrames, List<Long> markerFrames,
                               List<ExitWindow> exitWindows) {

        /**
         * Validiert und kopiert die Listen.
         */
        public MusicSegment {
            Objects.requireNonNull(id, "id must not be null");
            Objects.requireNonNull(tempoMap, "tempoMap must not be null");
            if (entryCueFrames < 0) {
                throw new IllegalArgumentException("entryCueFrames must be >= 0");
            }
            markerFrames = markerFrames == null ? List.of() : markerFrames.stream().sorted().toList();
            exitWindows = exitWindows == null ? List.of() : List.copyOf(exitWindows);
        }

        /**
         * Segment ohne Auftakt, Marker und Ausstiegsfenster.
         *
         * @param id       Segmentname
         * @param tempoMap Raster
         * @return Segment
         */
        public static MusicSegment simple(String id, TempoMap tempoMap) {
            return new MusicSegment(id, tempoMap, 0, List.of(), List.of());
        }
    }

    /**
     * Geplanter Segmentwechsel.
     *
     * @param fromId              Vorgänger-Segment
     * @param toId                Nachfolger-Segment
     * @param quantize            gewählter Modus
     * @param requestFrame        Frame der Anforderung
     * @param switchFrame         Umschaltpunkt (Raster-Linie, an der der erste Taktschlag des Nachfolgers liegt)
     * @param incomingStartFrame  Frame, ab dem die Audiodaten des Nachfolgers beginnen ({@code switchFrame - Auftakt})
     * @param crossfadeFrames     Crossfade-Länge (nur {@code IMMEDIATE_CROSSFADE}, sonst 0)
     */
    public record ScheduledTransition(String fromId, String toId, Quantize quantize, long requestFrame,
                                      long switchFrame, long incomingStartFrame, long crossfadeFrames) {
    }

    private final int sampleRate;
    private MusicSegment current;
    private long gridOriginFrame;
    private MusicSegment pendingSegment;
    private ScheduledTransition pending;

    /**
     * Erzeugt einen Scheduler.
     *
     * @param sampleRate Abtastrate in Hz (&gt; 0)
     */
    public MusicTransitionScheduler(int sampleRate) {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        this.sampleRate = sampleRate;
    }

    /**
     * Setzt das aktuell spielende Segment.
     *
     * @param segment         Segment
     * @param gridOriginFrame globaler Frame seines ersten Taktschlags (Raster-Ursprung)
     */
    public void start(MusicSegment segment, long gridOriginFrame) {
        this.current = Objects.requireNonNull(segment, "segment must not be null");
        this.gridOriginFrame = gridOriginFrame;
        this.pending = null;
        this.pendingSegment = null;
    }

    /**
     * Aktuelles Segment.
     *
     * @return Segment oder {@code null}, wenn noch keines gestartet wurde
     */
    public MusicSegment current() {
        return current;
    }

    /**
     * Globaler Frame des Raster-Ursprungs des aktuellen Segments.
     *
     * @return Frame
     */
    public long gridOriginFrame() {
        return gridOriginFrame;
    }

    /**
     * Wartender Wechsel.
     *
     * @return geplanter Wechsel, falls vorhanden
     */
    public Optional<ScheduledTransition> pending() {
        return Optional.ofNullable(pending);
    }

    /**
     * Berechnet die Raster-Linie für einen Quantisierungsmodus, ohne einen Wechsel zu planen
     * (z. B. für Stinger).
     *
     * @param quantize        Modus
     * @param requestFrame    globaler Anforderungs-Frame
     * @param preRollFrames   Vorlauf, der nicht vor dem Anforderungs-Frame beginnen darf
     * @return globaler Frame der Raster-Linie
     * @throws IllegalStateException wenn kein Segment läuft oder keine erlaubte Linie existiert
     */
    public long resolveGridFrame(Quantize quantize, long requestFrame, long preRollFrames) {
        if (current == null) {
            throw new IllegalStateException("no segment started");
        }
        Objects.requireNonNull(quantize, "quantize must not be null");
        if (quantize == Quantize.IMMEDIATE_CROSSFADE) {
            return requestFrame;
        }
        long minLocal = Math.max(0, requestFrame + preRollFrames - gridOriginFrame);
        TempoMap map = current.tempoMap();
        switch (quantize) {
            case NEXT_BEAT: {
                long k = map.firstBeatAtOrAfter(minLocal, sampleRate);
                for (int i = 0; i < MAX_SEARCH_STEPS; i++, k++) {
                    long local = map.beatFrame(k, sampleRate);
                    if (exitAllowed(local)) {
                        return gridOriginFrame + local;
                    }
                }
                break;
            }
            case NEXT_BAR: {
                long k = map.firstBarAtOrAfter(minLocal, sampleRate);
                for (int i = 0; i < MAX_SEARCH_STEPS; i++, k++) {
                    long local = map.barFrame(k, sampleRate);
                    if (exitAllowed(local)) {
                        return gridOriginFrame + local;
                    }
                }
                break;
            }
            default: {
                for (long marker : current.markerFrames()) {
                    if (marker >= minLocal && exitAllowed(marker)) {
                        return gridOriginFrame + marker;
                    }
                }
                break;
            }
        }
        throw new IllegalStateException("no allowed grid position for " + quantize);
    }

    private boolean exitAllowed(long localFrame) {
        List<ExitWindow> windows = current.exitWindows();
        if (windows.isEmpty()) {
            return true;
        }
        for (ExitWindow w : windows) {
            if (localFrame >= w.startFrame() && localFrame <= w.endFrame()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Plant einen Segmentwechsel; ein bereits wartender Wechsel wird ersetzt.
     *
     * @param next            Ziel-Segment
     * @param quantize        Modus
     * @param requestFrame    globaler Anforderungs-Frame
     * @param crossfadeFrames Crossfade-Länge für {@code IMMEDIATE_CROSSFADE} (sonst ignoriert)
     * @return geplanter Wechsel
     */
    public ScheduledTransition schedule(MusicSegment next, Quantize quantize, long requestFrame,
                                        long crossfadeFrames) {
        Objects.requireNonNull(next, "next must not be null");
        boolean immediate = quantize == Quantize.IMMEDIATE_CROSSFADE;
        long preRoll = immediate ? 0 : next.entryCueFrames();
        long grid = resolveGridFrame(quantize, requestFrame, preRoll);
        ScheduledTransition t = new ScheduledTransition(current.id(), next.id(), quantize, requestFrame, grid,
                grid - preRoll, immediate ? Math.max(0, crossfadeFrames) : 0);
        this.pending = t;
        this.pendingSegment = next;
        return t;
    }

    /**
     * Schreitet über einen Audio-Block {@code [blockStart, blockEnd)} und führt einen fälligen Wechsel aus
     * (ein bereits verstrichener Umschaltpunkt wird nachgeholt).
     *
     * @param blockStart erster Frame des Blocks
     * @param blockEnd   letzter Frame des Blocks (exklusive)
     * @return der ausgeführte Wechsel, falls sein Umschaltpunkt im Block liegt
     */
    public Optional<ScheduledTransition> advance(long blockStart, long blockEnd) {
        if (pending == null || pending.switchFrame() >= blockEnd) {
            return Optional.empty();
        }
        ScheduledTransition done = pending;
        this.current = pendingSegment;
        this.gridOriginFrame = done.switchFrame();
        this.pending = null;
        this.pendingSegment = null;
        return Optional.of(done);
    }
}
