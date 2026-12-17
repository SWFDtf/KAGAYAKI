package de.swfdtf.liveops;

import java.util.List;

/**
 * Eingebaute Telemetrie-Ereignisse der Engine ({@code #5823}).
 */
public final class TelemetryEvents {

    /** Alle eingebauten Ereignistypen (Eingabe für das Schema-Gate im Build). */
    public static final List<Class<? extends TelemetryEvent>> BUILT_IN = List.of(
            SessionStart.class, ChapterReached.class, FrameStats.class, SessionEnd.class,
            ChapterProgress.class, ChoiceSelected.class, SessionPause.class);

    private TelemetryEvents() {
    }

    /** Schritt eines Kapitels im Fortschritts-Funnel ({@code #5836}). */
    public enum ChapterStep {
        /** Kapitel begonnen. */
        START,
        /** Kapitel abgeschlossen. */
        COMPLETE,
        /** Kapitel endete in einem Ende. */
        ENDING
    }

    /**
     * Kapitelfortschritt ({@code #5836}).
     *
     * @param chapterIndex Kapitelindex
     * @param step Schritt (Start, Abschluss oder Ende)
     */
    @TelemetrySchema(name = "chapter_progress", version = 1)
    public record ChapterProgress(int chapterIndex, ChapterStep step) implements TelemetryEvent {
    }

    /**
     * Auswahl in einem Auswahlmenü ({@code #5837}). Enthält bewusst weder Sitzungs- noch Installations-ID.
     *
     * @param menuId Menükennung
     * @param choiceIndex gewählte Option
     */
    @TelemetrySchema(name = "choice_selected", version = 1)
    public record ChoiceSelected(int menuId, int choiceIndex) implements TelemetryEvent {
    }

    /**
     * Sitzungspause ({@code #5838}).
     *
     * @param pauseMillis Dauer der Pause in Millisekunden
     */
    @TelemetrySchema(name = "session_pause", version = 1)
    public record SessionPause(long pauseMillis) implements TelemetryEvent {
    }

    /** Grobe Plattformklasse (keine Geräte-IDs). */
    public enum Platform {
        /** Windows. */
        WINDOWS,
        /** macOS. */
        MACOS,
        /** Linux. */
        LINUX,
        /** Sonstige. */
        OTHER
    }

    /**
     * Sitzungsbeginn.
     *
     * @param platform Plattformklasse
     * @param engineMajor Engine-Hauptversion
     * @param engineMinor Engine-Nebenversion
     */
    @TelemetrySchema(name = "session_start", version = 1)
    public record SessionStart(Platform platform, int engineMajor, int engineMinor) implements TelemetryEvent {
    }

    /**
     * Kapitel erreicht.
     *
     * @param chapterIndex Kapitelindex
     * @param playMillis bisherige Spielzeit
     */
    @TelemetrySchema(name = "chapter_reached", version = 1)
    public record ChapterReached(int chapterIndex, long playMillis) implements TelemetryEvent {
    }

    /**
     * Aggregierte Frame-Statistik.
     *
     * @param frameP50Micros Median der Frame-Zeit
     * @param frameP99Micros 99. Perzentil der Frame-Zeit
     */
    @TelemetrySchema(name = "frame_stats", version = 1)
    public record FrameStats(int frameP50Micros, int frameP99Micros) implements TelemetryEvent {
    }

    /**
     * Sitzungsende.
     *
     * @param sessionMillis Sitzungsdauer
     */
    @TelemetrySchema(name = "session_end", version = 1)
    public record SessionEnd(long sessionMillis) implements TelemetryEvent {
    }
}
