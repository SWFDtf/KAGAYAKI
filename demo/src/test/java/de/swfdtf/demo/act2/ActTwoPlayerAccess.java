package de.swfdtf.demo.act2;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Öffentliche Brücke zu {@link ActTwoPlayer} für Tests anderer Pakete.
 */
public final class ActTwoPlayerAccess {

    private ActTwoPlayerAccess() {
    }

    /**
     * Ergebnis eines Durchlaufs.
     *
     * @param variables Variablen am Ende
     * @param labels    besuchte Labels
     * @param dialogues Dialogzeilen
     * @param ended     {@code true}, wenn die Laufzeit beendet ist
     */
    public record Result(Map<String, Object> variables, List<String> labels, List<String> dialogues, boolean ended) {
    }

    /**
     * Spielt ab einem Label mit vorbelegten Variablen (immer erste Option).
     *
     * @param project   Akt-2-Projektverzeichnis
     * @param entry     Startlabel
     * @param variables vorbelegte Variablen
     * @return Ergebnis
     */
    public static Result play(Path project, String entry, Map<String, Object> variables) {
        ActTwoPlayer.Result r = ActTwoPlayer.playPicks(project, entry, variables, null, List.of());
        return new Result(r.variables(), r.labels(), r.dialogues(), r.ended());
    }
}
