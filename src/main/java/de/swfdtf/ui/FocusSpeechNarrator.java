package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Vorlesetexte für das fokussierte Element ({@code #1366}): einheitlich {@code "<Art>: <Name>"}, abgeleitet aus
 * denselben Rollen und Namen wie die Plattform-Barrierefreiheit. Dient der Laufzeit (über
 * {@code TextToSpeechService}, also AVSpeech/{@code say}, SAPI bzw. Speech-Dispatcher) und der Studio-Vorschau.
 */
public final class FocusSpeechNarrator implements Consumer<String> {

    private static final int HISTORY = 50;

    private final ScreenManager screens;
    private final Consumer<String> speaker;
    private final List<String> history = new ArrayList<>();

    /**
     * Erzeugt den Vorleser.
     *
     * @param screens Screen-Verwaltung, deren Fokus beschrieben wird
     * @param speaker Sprachausgabe
     */
    public FocusSpeechNarrator(ScreenManager screens, Consumer<String> speaker) {
        this.screens = Objects.requireNonNull(screens, "screens");
        this.speaker = Objects.requireNonNull(speaker, "speaker");
    }

    /**
     * Beschreibt ein Widget.
     *
     * @param node Widget
     * @return Vorlesetext
     */
    public static String describe(UiNode node) {
        AccessibilityRole role = PlatformAccessibilityBridge.roleOf(node);
        String name = PlatformAccessibilityBridge.nameOf(node);
        String kind = role == null ? "Element" : switch (role) {
            case BUTTON -> "Schaltfläche";
            case CHECKBOX -> "Kontrollkästchen";
            case SLIDER -> "Schieberegler";
            case LIST_ITEM -> "Listeneintrag";
            default -> "Element";
        };
        String text = kind + ": " + (name == null || name.isBlank() ? "ohne Beschriftung" : name);
        return node.isEnabled() ? text : text + " (deaktiviert)";
    }

    /** Wird von {@link ScreenManager} bei jedem Fokuswechsel aufgerufen. */
    @Override
    public void accept(String fallbackLabel) {
        UiNode focused = screens.getFocusedNode();
        say(focused == null ? fallbackLabel : describe(focused));
    }

    /**
     * Audition einer Dialogzeile (Vorschau ohne Spielablauf).
     *
     * @param speakerName Sprecher oder {@code null}
     * @param line         Zeile
     */
    public void audition(String speakerName, String line) {
        say(speakerName == null || speakerName.isBlank() ? line : speakerName + ": " + line);
    }

    private void say(String text) {
        if (history.size() == HISTORY) {
            history.remove(0);
        }
        history.add(text);
        speaker.accept(text);
    }

    /**
     * Liefert die zuletzt vorgelesenen Texte (Inhalt der Vorschau-Spalte).
     *
     * @return Verlauf, ältester zuerst
     */
    public List<String> history() {
        return List.copyOf(history);
    }
}
