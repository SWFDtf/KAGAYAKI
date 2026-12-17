package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Voice-over-zu-Untertitel-Zeitcode-Synchronisation ({@code #2641}).
 *
 * <p>Liest SRT- oder WebVTT-Untertitel je Szene, quantisiert jede Cue-Zeit auf ganze Frames (Frame-Dauer
 * {@code 1000 / fps} ms, daher muss {@code fps} die Zahl 1000 teilen), erzeugt je vertonter Szene eine
 * WebVTT-Spur und meldet {@code SUBTITLE_DURATION_OVERRUN}, wenn die Sprachaudio einer Cue ihre
 * Anzeigedauer um mehr als 15 % überschreitet ({@code audioMs > anzeigeMs * 1,15}).
 * Die Sprachlängen liefert der Aufrufer, zum Beispiel über {@code AudioDecoder.probeDuration}.
 */
public final class VoiceSubtitleSyncService {

    /** Erlaubter Überhang der Sprachaudio gegenüber der Anzeigedauer in Prozent. */
    public static final int OVERRUN_TOLERANCE_PERCENT = 15;
    /** Diagnosecode für einen Überhang über {@link #OVERRUN_TOLERANCE_PERCENT}. */
    public static final String CODE_DURATION_OVERRUN = "SUBTITLE_DURATION_OVERRUN";
    /** Diagnosecode, wenn Anzahl Cues und Sprachclips einer Szene nicht übereinstimmen. */
    public static final String CODE_CUE_MISMATCH = "VOICE_CUE_MISMATCH";

    private static final Pattern TIMECODE = Pattern.compile(
            "(?:(\\d+):)?(\\d{1,2}):(\\d{2})[.,](\\d{3})\\s*-->\\s*(?:(\\d+):)?(\\d{1,2}):(\\d{2})[.,](\\d{3}).*");

    /**
     * Erstellt einen {@code VoiceSubtitleSyncService}; die Klasse besitzt nur statische Methoden.
     */
    public VoiceSubtitleSyncService() {
    }

    /**
     * Eine geparste Untertitel-Cue mit Zeiten in Millisekunden.
     *
     * @param startMs Beginn in Millisekunden
     * @param endMs Ende in Millisekunden
     * @param text Anzeigetext (Zeilen mit Zeilenumbruch)
     */
    public record SubtitleCue(long startMs, long endMs, String text) {

        /**
         * Prüft die Zeitwerte der Cue.
         *
         * @param startMs Beginn in Millisekunden
         * @param endMs Ende in Millisekunden
         * @param text Anzeigetext
         * @throws IllegalArgumentException wenn das Ende nicht nach dem Beginn liegt oder ein Wert negativ ist
         */
        public SubtitleCue {
            Objects.requireNonNull(text, "text");
            if (startMs < 0 || endMs <= startMs) {
                throw new IllegalArgumentException("Ungültige Cue-Zeiten: " + startMs + " -> " + endMs);
            }
        }
    }

    /**
     * Ein Befund der Synchronisation.
     *
     * @param sceneId betroffene Szene
     * @param code Diagnosecode ({@link #CODE_DURATION_OVERRUN} oder {@link #CODE_CUE_MISMATCH})
     * @param message menschenlesbare Beschreibung mit Cue-Index und Werten
     */
    public record Finding(String sceneId, String code, String message) {

        /**
         * Prüft, dass alle Felder gesetzt sind.
         *
         * @param sceneId betroffene Szene
         * @param code Diagnosecode
         * @param message Beschreibung
         * @throws NullPointerException wenn ein Feld {@code null} ist
         */
        public Finding {
            Objects.requireNonNull(sceneId, "sceneId");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * Ergebnis einer Synchronisation.
     *
     * @param vttBySceneId WebVTT-Spur je vertonter Szene (Schlüssel = Szenen-ID)
     * @param findings alle Befunde in Szenenreihenfolge
     */
    public record SyncResult(Map<String, String> vttBySceneId, List<Finding> findings) {

        /**
         * Erzeugt ein unveränderliches Ergebnis.
         *
         * @param vttBySceneId WebVTT-Spuren je Szene
         * @param findings Befunde
         * @throws NullPointerException wenn ein Argument {@code null} ist
         */
        public SyncResult {
            vttBySceneId = Map.copyOf(vttBySceneId);
            findings = List.copyOf(findings);
        }

        /**
         * Gibt an, ob mindestens ein Überhang gemeldet wurde.
         *
         * @return {@code true}, wenn ein {@link #CODE_DURATION_OVERRUN}-Befund existiert
         */
        public boolean hasDurationOverrun() {
            return findings.stream().anyMatch(f -> CODE_DURATION_OVERRUN.equals(f.code()));
        }
    }

    /**
     * Parst SRT- oder WebVTT-Text in Cues. Zeilen ohne Zeitcode werden als Index- bzw. Kopfzeilen ignoriert.
     *
     * @param subtitleText Untertiteltext
     * @return Cues in Dateireihenfolge
     * @throws NullPointerException wenn {@code subtitleText} {@code null} ist
     */
    public static List<SubtitleCue> parseCues(String subtitleText) {
        Objects.requireNonNull(subtitleText, "subtitleText");
        List<SubtitleCue> cues = new ArrayList<>();
        String[] lines = subtitleText.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher m = TIMECODE.matcher(lines[i].trim());
            if (!m.matches()) {
                continue;
            }
            long start = toMillis(m.group(1), m.group(2), m.group(3), m.group(4));
            long end = toMillis(m.group(5), m.group(6), m.group(7), m.group(8));
            StringBuilder text = new StringBuilder();
            for (int j = i + 1; j < lines.length && !lines[j].isBlank(); j++) {
                if (text.length() > 0) {
                    text.append('\n');
                }
                text.append(lines[j]);
            }
            cues.add(new SubtitleCue(start, end, text.toString()));
        }
        return cues;
    }

    /**
     * Quantisiert eine Zeit in Millisekunden auf die nächste Frame-Grenze.
     *
     * @param ms Zeit in Millisekunden
     * @param fps Bilder pro Sekunde (muss 1000 teilen)
     * @return Zeit in Millisekunden, die ein ganzzahliges Vielfaches von {@code 1000 / fps} ist
     * @throws IllegalArgumentException wenn {@code fps} nicht 1000 teilt
     */
    public static long quantizeToFrame(long ms, int fps) {
        requireFps(fps);
        long frameMs = 1000L / fps;
        return Math.round(ms / (double) frameMs) * frameMs;
    }

    /**
     * Erzeugt aus Untertiteln und Sprachlängen je Szene WebVTT-Spuren und Befunde.
     *
     * @param subtitleTextBySceneId SRT-/WebVTT-Text je Szene; nur vertonte Szenen erzeugen eine Spur
     * @param audioSecondsByScene Sprachlängen in Sekunden je Szene, in Cue-Reihenfolge
     * @param fps Bilder pro Sekunde (muss 1000 teilen, z. B. 25)
     * @return Spuren je vertonter Szene und Befunde
     * @throws NullPointerException wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn {@code fps} nicht 1000 teilt oder eine Sprachlänge negativ ist
     */
    public static SyncResult sync(
            Map<String, String> subtitleTextBySceneId,
            Map<String, List<Double>> audioSecondsByScene,
            int fps) {
        Objects.requireNonNull(subtitleTextBySceneId, "subtitleTextBySceneId");
        Objects.requireNonNull(audioSecondsByScene, "audioSecondsByScene");
        requireFps(fps);
        Map<String, String> vtt = new LinkedHashMap<>();
        List<Finding> findings = new ArrayList<>();
        for (Map.Entry<String, List<Double>> voiced : audioSecondsByScene.entrySet()) {
            String sceneId = voiced.getKey();
            List<SubtitleCue> cues = parseCues(subtitleTextBySceneId.getOrDefault(sceneId, ""));
            List<Double> audio = voiced.getValue();
            List<SubtitleCue> quantized = new ArrayList<>();
            for (SubtitleCue cue : cues) {
                long start = quantizeToFrame(cue.startMs(), fps);
                long end = quantizeToFrame(cue.endMs(), fps);
                quantized.add(new SubtitleCue(start, Math.max(end, start + 1000L / fps), cue.text()));
            }
            if (quantized.size() != audio.size()) {
                findings.add(new Finding(sceneId, CODE_CUE_MISMATCH,
                        "Szene hat " + quantized.size() + " Untertitel-Cues, aber " + audio.size()
                                + " Sprachclips"));
            }
            int pairs = Math.min(quantized.size(), audio.size());
            for (int i = 0; i < pairs; i++) {
                SubtitleCue cue = quantized.get(i);
                double seconds = audio.get(i);
                if (seconds < 0 || Double.isNaN(seconds)) {
                    throw new IllegalArgumentException("Ungültige Sprachlänge in Szene " + sceneId);
                }
                long audioMs = Math.round(seconds * 1000.0);
                long displayMs = cue.endMs() - cue.startMs();
                if (audioMs * 100 > displayMs * (100L + OVERRUN_TOLERANCE_PERCENT)) {
                    findings.add(new Finding(sceneId, CODE_DURATION_OVERRUN, "Cue " + (i + 1) + ": Sprache "
                            + audioMs + " ms > Anzeige " + displayMs + " ms (+" + OVERRUN_TOLERANCE_PERCENT
                            + " % überschritten)"));
                }
            }
            vtt.put(sceneId, toWebVtt(quantized));
        }
        return new SyncResult(vtt, findings);
    }

    /**
     * Formatiert quantisierte Cues als WebVTT-Dokument mit ganzzahligen Millisekunden.
     *
     * @param cues Cues mit frame-quantisierten Zeiten
     * @return WebVTT-Text
     */
    static String toWebVtt(List<SubtitleCue> cues) {
        StringBuilder out = new StringBuilder("WEBVTT\n\n");
        for (SubtitleCue cue : cues) {
            out.append(formatTime(cue.startMs())).append(" --> ").append(formatTime(cue.endMs())).append('\n');
            out.append(cue.text()).append("\n\n");
        }
        return out.toString();
    }

    private static String formatTime(long ms) {
        long hours = ms / 3_600_000L;
        long minutes = ms / 60_000L % 60;
        long seconds = ms / 1000L % 60;
        long millis = ms % 1000L;
        return String.format(Locale.ROOT, "%02d:%02d:%02d.%03d", hours, minutes, seconds, millis);
    }

    private static long toMillis(String hours, String minutes, String seconds, String millis) {
        long h = hours == null ? 0 : Long.parseLong(hours);
        return h * 3_600_000L + Long.parseLong(minutes) * 60_000L + Long.parseLong(seconds) * 1000L
                + Long.parseLong(millis);
    }

    private static void requireFps(int fps) {
        if (fps <= 0 || 1000 % fps != 0) {
            throw new IllegalArgumentException("fps muss 1000 teilen (z. B. 25), war: " + fps);
        }
    }
}
