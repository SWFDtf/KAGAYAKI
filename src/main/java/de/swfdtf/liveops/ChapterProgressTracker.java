package de.swfdtf.liveops;

import de.swfdtf.parser.ScriptRuntime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Bindet Kapitelfortschritts-Ereignisse ({@link TelemetryEvents.ChapterProgress}) an den Kapitelfluss einer
 * {@link ScriptRuntime} ({@code #5836}).
 *
 * <p>Beim Betreten eines registrierten Kapitel-Startlabels wird für das vorherige aktive Kapitel
 * {@link TelemetryEvents.ChapterStep#COMPLETE} und für das neue Kapitel {@link TelemetryEvents.ChapterStep#START}
 * erzeugt. Beim Skriptende wird das laufende Kapitel abgeschlossen; bei Endungs-Labels wird zusätzlich
 * {@link TelemetryEvents.ChapterStep#ENDING} gemeldet. Alle Sendungen laufen ausschließlich über
 * {@link TelemetryRecorder} (also nur bei aktiver Einwilligung).
 */
public final class ChapterProgressTracker {

    private final TelemetryRecorder recorder;
    private final Map<String, Integer> chapterStartLabels;
    private final Set<String> endingLabels;
    private Integer activeChapter;
    private int emittedCount;

    /**
     * Erstellt einen Tracker mit den Start-Labels der Kapitel und optionalen Endungs-Labels.
     *
     * @param recorder           Telemetrie-Recorder (einwilligungsgeschützt)
     * @param chapterStartLabels Zuordnung Start-Labelname → Kapitelindex
     * @param endingLabels       Labelnamen, die ein Ende markieren (darf leer sein)
     */
    public ChapterProgressTracker(
            TelemetryRecorder recorder,
            Map<String, Integer> chapterStartLabels,
            Set<String> endingLabels
    ) {
        this.recorder = Objects.requireNonNull(recorder, "recorder");
        this.chapterStartLabels = Map.copyOf(new LinkedHashMap<>(
                Objects.requireNonNull(chapterStartLabels, "chapterStartLabels")));
        this.endingLabels = endingLabels == null ? Set.of() : Set.copyOf(new LinkedHashSet<>(endingLabels));
    }

    /**
     * Hängt diesen Tracker an eine {@link ScriptRuntime}, sodass Labelwechsel und Skriptende automatisch
     * Fortschrittsereignisse erzeugen.
     *
     * @param runtime aktive Skript-Laufzeit
     * @return {@code this}
     */
    public ChapterProgressTracker attach(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime");
        runtime.addLabelListener(this::onLabelEntered);
        runtime.addEndListener(this::onScriptEnded);
        return this;
    }

    /**
     * Reagiert auf ein betretenes Skript-Label.
     *
     * @param labelName betretenes Label
     */
    public synchronized void onLabelEntered(String labelName) {
        if (labelName == null || labelName.isBlank()) {
            return;
        }
        Integer nextChapter = chapterStartLabels.get(labelName);
        if (nextChapter != null) {
            if (activeChapter != null && !activeChapter.equals(nextChapter)) {
                emit(activeChapter, TelemetryEvents.ChapterStep.COMPLETE);
            }
            if (!nextChapter.equals(activeChapter)) {
                activeChapter = nextChapter;
                emit(nextChapter, TelemetryEvents.ChapterStep.START);
            }
            return;
        }
        if (isEndingLabel(labelName)) {
            int chapter = activeChapter != null ? activeChapter : 0;
            if (activeChapter != null) {
                emit(activeChapter, TelemetryEvents.ChapterStep.COMPLETE);
                activeChapter = null;
            }
            emit(chapter, TelemetryEvents.ChapterStep.ENDING);
        }
    }

    /**
     * Schließt ein noch laufendes Kapitel am Skriptende ab.
     */
    public synchronized void onScriptEnded() {
        if (activeChapter != null) {
            int finished = activeChapter;
            activeChapter = null;
            emit(finished, TelemetryEvents.ChapterStep.COMPLETE);
        }
    }

    /**
     * Anzahl bisher erfolgreich (mit Einwilligung) gesendeter Fortschrittsereignisse.
     *
     * @return Anzahl gesendeter Ereignisse
     */
    public synchronized int emittedCount() {
        return emittedCount;
    }

    private boolean isEndingLabel(String labelName) {
        if (endingLabels.contains(labelName)) {
            return true;
        }
        String lower = labelName.toLowerCase(Locale.ROOT);
        return endingLabels.isEmpty() && (lower.startsWith("ending_") || lower.equals("ending"));
    }

    private void emit(int chapterIndex, TelemetryEvents.ChapterStep step) {
        try {
            if (recorder.record(new TelemetryEvents.ChapterProgress(chapterIndex, step))) {
                emittedCount++;
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Kapitelfortschritt konnte nicht gesendet werden", ex);
        }
    }
}
