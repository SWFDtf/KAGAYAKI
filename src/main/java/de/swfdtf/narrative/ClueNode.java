package de.swfdtf.narrative;

import java.util.List;
import java.util.Objects;

/**
 * Knoten des Ermittlungsbretts ({@code #4230}).
 *
 * @param id     eindeutige ID
 * @param title  Anzeigetitel
 * @param type   Art
 * @param alibis mit dem Hinweis verknüpfte Alibis
 */
public record ClueNode(String id, String title, ClueType type, List<AlibiTag> alibis) {

    /** Prüft die Komponenten. */
    public ClueNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(type, "type");
        alibis = List.copyOf(alibis);
    }
}
