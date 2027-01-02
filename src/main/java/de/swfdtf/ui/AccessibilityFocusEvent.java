package de.swfdtf.ui;

import de.swfdtf.core.EngineEvent;

/**
 * Fokuswechsel für Screenreader und Braille-Zeile ({@code #2526}).
 *
 * @param id   Kennung des Elements, etwa {@code choice_3}
 * @param role Rolle
 */
public record AccessibilityFocusEvent(String id, AccessibilityRole role) implements EngineEvent {
}
