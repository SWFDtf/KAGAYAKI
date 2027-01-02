package de.swfdtf.core;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Regelsatz für Speedrun- und Turniermodus ({@code #2510}).
 */
public final class InputFairnessGuard {

    /**
     * Was im Turnier erlaubt ist.
     *
     * @param name            Name des Regelsatzes
     * @param allowMacros     Makros erlaubt
     * @param allowTurbo      Turbo-Wiederholung erlaubt
     * @param allowUpPriority SOCD „Oben gewinnt“ erlaubt
     */
    public record TournamentRuleset(String name, boolean allowMacros, boolean allowTurbo, boolean allowUpPriority) {

        /** Alles gesperrt. */
        public static final TournamentRuleset STRICT = new TournamentRuleset("strict", false, false, false);

        /** Prüft den Namen. */
        public TournamentRuleset {
            Objects.requireNonNull(name, "name");
        }

        /**
         * Fingerabdruck für das Replay.
         *
         * @return CRC32 über Name und Schalter
         */
        public long hash() {
            CRC32 crc = new CRC32();
            crc.update((name + '|' + allowMacros + '|' + allowTurbo + '|' + allowUpPriority)
                    .getBytes(StandardCharsets.UTF_8));
            return crc.getValue();
        }
    }

    private final TournamentRuleset ruleset;

    /**
     * Aktiviert einen Regelsatz.
     *
     * @param ruleset Regelsatz
     */
    public InputFairnessGuard(TournamentRuleset ruleset) {
        this.ruleset = Objects.requireNonNull(ruleset, "ruleset");
    }

    /**
     * Gibt an, ob eine virtuelle Quelle angemeldet werden darf.
     *
     * @param source Quelle
     * @return {@code false} für Makros, wenn der Regelsatz sie verbietet
     */
    public boolean allows(VirtualActionSource source) {
        return ruleset.allowMacros() || !(source instanceof AccessibilityMacro);
    }

    /**
     * Gibt an, ob Turbo-Wiederholung erlaubt ist.
     *
     * @return Regelwert
     */
    public boolean turboAllowed() {
        return ruleset.allowTurbo();
    }

    /**
     * Ersetzt einen verbotenen SOCD-Modus.
     *
     * @param requested gewünschter Modus
     * @return der Modus oder {@code NEUTRAL}
     */
    public SimultaneousOppositeCardinalFilter.Mode socdMode(SimultaneousOppositeCardinalFilter.Mode requested) {
        return requested == SimultaneousOppositeCardinalFilter.Mode.UP_PRIORITY && !ruleset.allowUpPriority()
                ? SimultaneousOppositeCardinalFilter.Mode.NEUTRAL : requested;
    }

    /**
     * Schreibt den Regel-Hash an den Anfang eines Replays.
     *
     * @param replay noch leeres Replay
     */
    public void writeHeader(InputReplayStream replay) {
        replay.append(new InputReplayStream.Event(0, InputReplayStream.Kind.RULESET, ruleset.hash()));
    }
}
