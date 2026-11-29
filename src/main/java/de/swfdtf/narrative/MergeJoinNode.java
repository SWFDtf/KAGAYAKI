package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Zusammenführungsknoten des Story-Flowchart-IR ({@code #4222}): Punkt hinter einem {@code menu}, {@code if} oder
 * {@code match}, an dem die durchfallenden Zweige wieder zusammenlaufen.
 *
 * @param id         deterministische Topologie-ID
 * @param key        stabiler Schlüssel
 * @param ownerLabel Label, in dem die Verzweigung steht
 */
public record MergeJoinNode(int id, String key, String ownerLabel) implements StoryNode {

    /** Prüft die Komponenten. */
    public MergeJoinNode {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(ownerLabel, "ownerLabel");
    }
}
