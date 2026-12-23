package de.swfdtf.ui;

import java.util.Objects;

/**
 * Bedienereignis der Oberfläche, unabhängig vom Eingabegerät ({@code #2015}): lokale Eingabe und Companion-Gerät
 *
 * erzeugen dasselbe Ereignis.
 *
 * @param action Aktion, z. B. {@code use_item}, {@code travel} oder {@code advance}
 * @param target Ziel der Aktion (Gegenstands- oder Orts-ID) oder leer
 */
public record UiEvent(String action, String target) {

    /** Prüft die Aktion und ersetzt ein fehlendes Ziel durch Leertext. */
    public UiEvent {
        Objects.requireNonNull(action, "action");
        target = target == null ? "" : target;
    }
}
