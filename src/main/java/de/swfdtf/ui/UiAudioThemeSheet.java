package de.swfdtf.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Zentrale Zuordnung von Widget-Rollen zu UI-Klängen, Tonhöhen-Jitter und Ducking ({@code #1946}).
 *
 * <p>Widgets speichern nur ihre Rolle; der Token wird erst beim Abspielen aufgelöst, sodass ein Überschreiben
 * sofort für alle Widgets der Rolle gilt.</p>
 */
public final class UiAudioThemeSheet {

    /** Rolle für Schaltflächen. */
    public static final String BUTTON_PRIMARY = "button.primary";
    /** Rolle für Reiter. */
    public static final String TAB = "tab";
    /** Rolle beim Öffnen eines modalen Screens. */
    public static final String MODAL_OPEN = "modal.open";
    /** Rolle für Schieberegler-Schritte. */
    public static final String SLIDER_TICK = "slider.tick";
    /** Rolle aller übrigen Widgets. */
    public static final String WIDGET = "widget";

    /**
     * Audio-Token einer Rolle.
     *
     * @param cue         {@code tone:<Hz>}, Cue-ID oder Asset-Pfad
     * @param volume      Lautstärke in {@code [0, 1]}
     * @param pitchJitter maximale zufällige Tonhöhenabweichung ({@code 0.02} = 2 %)
     * @param duckGain    Absenkung von Musik/Ambiente, {@code 1} ohne Ducking
     * @param duckSeconds Dauer der Absenkung
     */
    public record Token(String cue, float volume, float pitchJitter, float duckGain, double duckSeconds) {

        /** Prüft die Wertebereiche. */
        public Token {
            Objects.requireNonNull(cue, "cue");
            if (!(volume >= 0.0f && volume <= 1.0f && pitchJitter >= 0.0f && pitchJitter < 1.0f
                    && duckGain >= 0.0f && duckGain <= 1.0f && duckSeconds >= 0.0)) {
                throw new IllegalArgumentException("Token außerhalb des Bereichs: " + cue);
            }
        }
    }

    private final Map<String, Token> tokens = new HashMap<>();

    /** Erzeugt das Standard-Theme mit leisen synthetischen Ticks. */
    public UiAudioThemeSheet() {
        tokens.put(BUTTON_PRIMARY, new Token("tone:880", 0.3f, 0.02f, 1.0f, 0.0));
        tokens.put(TAB, new Token("tone:740", 0.3f, 0.02f, 1.0f, 0.0));
        tokens.put(MODAL_OPEN, new Token("tone:520", 0.35f, 0.0f, 0.6f, 0.25));
        tokens.put(SLIDER_TICK, new Token("tone:1320", 0.2f, 0.01f, 1.0f, 0.0));
        tokens.put(WIDGET, new Token("tone:660", 0.2f, 0.02f, 1.0f, 0.0));
    }

    /**
     * Überschreibt oder ergänzt den Token einer Rolle.
     *
     * @param role  Rolle
     * @param token neuer Token
     * @return dieses Theme
     */
    public UiAudioThemeSheet override(String role, Token token) {
        tokens.put(Objects.requireNonNull(role, "role"), Objects.requireNonNull(token, "token"));
        return this;
    }

    /**
     * Löst eine Rolle auf; unbekannte Rollen fallen auf {@link #WIDGET} zurück.
     *
     * @param role Rolle
     * @return aktueller Token
     */
    public Token resolve(String role) {
        Token token = tokens.get(role);
        return token != null ? token : tokens.get(WIDGET);
    }

    /**
     * Liefert die Rolle eines Widgets: ausdrücklich gesetzt oder nach Typ.
     *
     * @param node Widget
     * @return Rolle
     */
    public static String roleOf(UiNode node) {
        if (node.getAudioRole() != null) {
            return node.getAudioRole();
        }
        return switch (node) {
            case Slider ignored -> SLIDER_TICK;
            case TextButton ignored -> BUTTON_PRIMARY;
            case TabPanel ignored -> TAB;
            default -> WIDGET;
        };
    }
}
