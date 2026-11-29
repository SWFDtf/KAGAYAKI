package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Szenenknoten des Story-Flowchart-IR ({@code #4222}): ein {@code label} oder ein Unterabschnitt eines Labels
 * (Rumpf einer Menüoption bzw. eines Bedingungszweigs).
 *
 * @param id         deterministische Topologie-ID
 * @param key        stabiler Schlüssel (z. B. {@code label:kapitel_1})
 * @param label      zugehöriges Skript-Label
 * @param sourceFile Quelldatei oder {@code null} für extern/nicht definierte Ziele
 * @param lineNumber 1-basierte Zeile oder {@code 0}
 */
public record SceneNode(int id, String key, String label, String sourceFile, int lineNumber) implements StoryNode {

    /** Prüft die Komponenten. */
    public SceneNode {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
    }
}
