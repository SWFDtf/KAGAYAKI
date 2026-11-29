package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Gerichtete Kante des Story-Flowchart-IR ({@code #4222}).
 *
 * @param id         deterministische Topologie-ID (Index in {@link StoryGraph#edges()})
 * @param from       ID des Quellknotens
 * @param to         ID des Zielknotens
 * @param kind       Kantenart
 * @param text       Anzeigetext (Menüoption, {@code timeout(ms)}, {@code else} …) oder {@code null}
 * @param guard      Bedingung oder {@code null} (unbedingt)
 * @param lineNumber 1-basierte Quellzeile oder {@code 0}
 */
public record ChoiceEdge(int id, int from, int to, Kind kind, String text, ConditionGuard guard, int lineNumber) {

    /** Kantenart. */
    public enum Kind {
        /** {@code jump <label>}. */
        JUMP,
        /** {@code call <label>} (Rückkehr an die Aufrufstelle). */
        CALL,
        /** Menüoption. */
        CHOICE,
        /** Zweig eines {@code if}/{@code elif}/{@code else} oder {@code match}. */
        BRANCH,
        /** Zeitüberschreitung eines Menüs ({@code timeout(ms)}). */
        TIMEOUT,
        /** Ereignis-Auslöser ({@code after}, {@code on_interact}, {@code on_collide} …). */
        EVENT,
        /** Rückführung eines Zweigs in den {@link MergeJoinNode}. */
        MERGE,
        /** Durchfallen ans Folgelabel derselben Datei. */
        FALLTHROUGH
    }

    /** Prüft die Komponenten. */
    public ChoiceEdge {
        Objects.requireNonNull(kind, "kind");
    }

    /**
     * Liefert die Zeitüberschreitung einer {@link Kind#TIMEOUT}-Kante aus dem Text {@code timeout(ms)}.
     *
     * @return Millisekunden
     * @throws IllegalStateException wenn die Kante keine Timeout-Kante ist
     */
    public long timeoutMillis() {
        if (kind != Kind.TIMEOUT || text == null || !text.startsWith("timeout(") || !text.endsWith(")")) {
            throw new IllegalStateException("keine timeout(ms)-Kante: " + this);
        }
        return Long.parseLong(text.substring("timeout(".length(), text.length() - 1));
    }
}
