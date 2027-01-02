package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Verschiebt Untertitel, wenn eine Aufnahme am Anfang gekürzt oder verlängert wurde ({@code #2745}).
 */
public final class SubtitleRetimer {

    private SubtitleRetimer() {
    }

    /**
     * Passt Untertitel an eine neue Aufnahme an.
     *
     * @param cues    Untertitel zur alten Aufnahme
     * @param oldTake alte Aufnahme
     * @param newTake neu gemasterte Aufnahme
     * @return verschobene Untertitel
     * @throws IOException wenn eine Aufnahme nicht lesbar ist
     */
    public static List<VoiceSubtitleSyncService.SubtitleCue> retime(List<VoiceSubtitleSyncService.SubtitleCue> cues,
            Path oldTake, Path newTake) throws IOException {
        long delta = Math.round((AudioDecoder.decode(newTake).durationSeconds()
                - AudioDecoder.decode(oldTake).durationSeconds()) * 1000);
        return cues.stream().map(cue -> {
            long start = Math.max(0, cue.startMs() + delta);
            return new VoiceSubtitleSyncService.SubtitleCue(start, Math.max(start + 1, cue.endMs() + delta),
                    cue.text());
        }).toList();
    }
}
