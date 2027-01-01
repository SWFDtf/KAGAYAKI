package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministischer Audio-Zustand einer Zwischensequenz ({@code #2147}): der Zustand zu einem Zeitpunkt hängt nur
 * von den Ereignissen ab, nicht vom Weg dorthin, daher lässt sich vor- und zurückspulen.
 */
public final class CutsceneAudioTimeline {

    /**
     * Ein Klang auf der Zeitleiste.
     *
     * @param id       Name
     * @param start    Beginn in Sekunden
     * @param duration Länge in Sekunden
     * @param gain     Zielpegel
     * @param fadeIn   Einblenden in Sekunden
     * @param fadeOut  Ausblenden in Sekunden
     */
    public record Clip(String id, double start, double duration, float gain, double fadeIn, double fadeOut) {
    }

    /**
     * Wechsel des Halls.
     *
     * @param time   Zeitpunkt
     * @param preset Name
     * @param fade   Überblendzeit
     */
    public record ReverbChange(double time, String preset, double fade) {
    }

    /**
     * Ein hörbarer Klang.
     *
     * @param id     Name
     * @param offset Position im Klang in Sekunden
     * @param gain   Pegel mit Hüllkurve
     */
    public record Voice(String id, double offset, float gain) {
    }

    /**
     * Zustand zu einem Zeitpunkt.
     *
     * @param voices         hörbare Klänge
     * @param reverbFrom     voriges Hall-Preset
     * @param reverbTo       aktuelles Preset
     * @param reverbProgress Stand der Überblendung {@code 0..1}
     */
    public record State(List<Voice> voices, String reverbFrom, String reverbTo, float reverbProgress) {
    }

    private final List<Clip> clips = new ArrayList<>();
    private final List<ReverbChange> reverbs = new ArrayList<>();

    /** Erzeugt eine leere Zeitleiste ohne Hall ({@code "none"}). */
    public CutsceneAudioTimeline() {
    }

    /**
     * Fügt einen Klang hinzu.
     *
     * @param clip Klang
     */
    public void add(Clip clip) {
        clips.add(clip);
    }

    /**
     * Fügt einen Hallwechsel hinzu.
     *
     * @param change Wechsel
     */
    public void add(ReverbChange change) {
        reverbs.add(change);
        reverbs.sort(java.util.Comparator.comparingDouble(ReverbChange::time));
    }

    /**
     * Zustand beim Springen an eine Stelle.
     *
     * @param time Sekunden
     * @return Zustand
     */
    public State stateAt(double time) {
        List<Voice> voices = new ArrayList<>();
        for (Clip clip : clips) {
            double offset = time - clip.start();
            if (offset >= 0 && offset < clip.duration()) {
                double in = clip.fadeIn() > 0 ? Math.min(1, offset / clip.fadeIn()) : 1;
                double out = clip.fadeOut() > 0 ? Math.min(1, (clip.duration() - offset) / clip.fadeOut()) : 1;
                voices.add(new Voice(clip.id(), offset, (float) (clip.gain() * Math.min(in, out))));
            }
        }
        String from = "none";
        String to = "none";
        float progress = 1;
        for (ReverbChange change : reverbs) {
            if (change.time() <= time) {
                from = to;
                to = change.preset();
                progress = change.fade() > 0 ? (float) Math.min(1, (time - change.time()) / change.fade()) : 1;
            }
        }
        return new State(voices, from, to, progress);
    }
}
