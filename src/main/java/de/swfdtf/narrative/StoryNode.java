package de.swfdtf.narrative;

/**
 * Knoten des Story-Flowchart-IR ({@code #4222}).
 *
 * <p>Die {@link #id()} ist die deterministische Topologie-ID, die {@link StoryGraph.Builder#build()} unabhängig von
 * der Einfügereihenfolge vergibt; {@link #key()} ist der stabile, eindeutige Schlüssel aus der Extraktion.</p>
 */
public sealed interface StoryNode permits SceneNode, MergeJoinNode {

    /**
     * Liefert die deterministische Topologie-ID (Index in {@link StoryGraph#nodes()}).
     *
     * @return Knoten-ID ab 0
     */
    int id();

    /**
     * Liefert den stabilen Knotenschlüssel.
     *
     * @return eindeutiger Schlüssel
     */
    String key();
}
