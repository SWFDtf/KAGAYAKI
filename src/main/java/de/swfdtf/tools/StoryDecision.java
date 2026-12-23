package de.swfdtf.tools;

/**
 * Eine Spielerentscheidung an einem Haltepunkt der Story ({@code #5408}, {@code #5409}).
 *
 * @param kind   Art der Entscheidung
 * @param option Optionsindex bei {@link Kind#CHOICE}, sonst {@code -1}
 * @param text   Eingabetext bei {@link Kind#INPUT}, sonst {@code null}
 */
public record StoryDecision(Kind kind, int option, String text) {

    /** Art der Entscheidung. */
    public enum Kind {
        /** Menüauswahl. */
        CHOICE,
        /** Texteingabe. */
        INPUT,
        /** Ablauf eines Menü-Zeitlimits. */
        TIMEOUT
    }

    static StoryDecision choice(int option) {
        return new StoryDecision(Kind.CHOICE, option, null);
    }

    static StoryDecision input(String text) {
        return new StoryDecision(Kind.INPUT, -1, text);
    }

    static StoryDecision timeout() {
        return new StoryDecision(Kind.TIMEOUT, -1, null);
    }
}
