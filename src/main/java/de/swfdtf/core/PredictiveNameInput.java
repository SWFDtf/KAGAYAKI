package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Namenseingabe per Controller mit acht Buchstabengruppen und Wortvorschlägen ({@code #2498}). L1 schaltet die
 * Großschreibung um, R1 löscht, Y setzt ein Leerzeichen. Nicht thread-sicher.
 */
public final class PredictiveNameInput {

    private static final String[] GROUPS = {"ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ"};

    private final List<String> words;
    private final StringBuilder done = new StringBuilder();
    private final StringBuilder groups = new StringBuilder();
    private boolean shift = true;

    /**
     * Erstellt die Eingabe.
     *
     * @param words Wortliste für Vorschläge, häufigste zuerst
     */
    public PredictiveNameInput(List<String> words) {
        this.words = List.copyOf(words);
    }

    /**
     * Wählt eine Buchstabengruppe (z. B. Stick-Richtung plus A).
     *
     * @param group 0 bis 7
     */
    public void pressGroup(int group) {
        groups.append(Math.clamp(group, 0, GROUPS.length - 1));
    }

    /**
     * Liefert die Gruppe eines Buchstabens.
     *
     * @param letter Buchstabe A bis Z
     * @return Gruppe oder -1
     */
    public static int groupOf(char letter) {
        char upper = Character.toUpperCase(letter);
        for (int i = 0; i < GROUPS.length; i++) {
            if (GROUPS[i].indexOf(upper) >= 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Liefert bis zu drei Wörter, die zu den bisherigen Gruppen passen.
     *
     * @return Vorschläge
     */
    public List<String> suggestions() {
        if (groups.isEmpty()) {
            return List.of();
        }
        return words.stream().filter(this::matches).limit(3).toList();
    }

    /**
     * Übernimmt einen Vorschlag.
     *
     * @param index Position in {@link #suggestions()}
     */
    public void accept(int index) {
        List<String> found = suggestions();
        if (index >= 0 && index < found.size()) {
            done.append(found.get(index));
            groups.setLength(0);
        }
    }

    /**
     * Diktat-Anbindung: übernimmt erkannten Text ohne Steuerzeichen.
     *
     * @param text erkannter Text
     */
    public void dictate(String text) {
        text.codePoints().filter(c -> !Character.isISOControl(c)).forEach(done::appendCodePoint);
    }

    /**
     * Schnelltasten.
     *
     * @param button GLFW-Gamepad-Taste
     */
    public void handleButton(int button) {
        if (button == GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER) {
            shift = !shift;
        } else if (button == GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER) {
            backspace();
        } else if (button == GLFW.GLFW_GAMEPAD_BUTTON_Y) {
            done.append(literal()).append(' ');
            groups.setLength(0);
        }
    }

    /**
     * Liefert den Text.
     *
     * @return fertiger Teil plus die ersten Buchstaben der offenen Gruppen
     */
    public String text() {
        return done + literal();
    }

    private void backspace() {
        if (!groups.isEmpty()) {
            groups.setLength(groups.length() - 1);
        } else if (!done.isEmpty()) {
            done.setLength(done.offsetByCodePoints(done.length(), -1));
        }
    }

    private String literal() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < groups.length(); i++) {
            String letter = GROUPS[groups.charAt(i) - '0'].substring(0, 1);
            out.append(i == 0 && shift ? letter : letter.toLowerCase(Locale.ROOT));
        }
        return out.toString();
    }

    private boolean matches(String word) {
        if (word.length() < groups.length()) {
            return false;
        }
        for (int i = 0; i < groups.length(); i++) {
            if (groupOf(word.charAt(i)) != groups.charAt(i) - '0') {
                return false;
            }
        }
        return true;
    }
}
