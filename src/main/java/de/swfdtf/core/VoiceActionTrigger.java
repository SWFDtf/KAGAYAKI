package de.swfdtf.core;

import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.IntConsumer;

/**
 * Wählt Dialog-Optionen aus erkannten Sprach-Tokens wie {@code choice_2} ({@code #2525}). Die Spracherkennung selbst
 * liefert der Aufrufer.
 */
public final class VoiceActionTrigger {

    private static final double MIN_CONFIDENCE = 0.80;
    private static final String PREFIX = "choice_";

    private final IntConsumer choose;

    /**
     * Erzeugt die Instanz.
     *
     * @param choose erhält die Option ab 1
     */
    public VoiceActionTrigger(IntConsumer choose) {
        this.choose = Objects.requireNonNull(choose, "choose");
    }

    /**
     * Verarbeitet ein erkanntes Token.
     *
     * @param token      Token
     * @param confidence Sicherheit der Erkennung
     * @return gewählte Option oder leer
     */
    public OptionalInt recognized(String token, double confidence) {
        if (token == null || !(confidence >= MIN_CONFIDENCE) || !token.matches(PREFIX + "[1-9][0-9]?")) {
            return OptionalInt.empty();
        }
        int option = Integer.parseInt(token.substring(PREFIX.length()));
        choose.accept(option);
        return OptionalInt.of(option);
    }
}
