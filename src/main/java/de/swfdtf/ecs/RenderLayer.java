package de.swfdtf.ecs;

/**
 * Unveränderliche Shared-Component für Render-Ebenen und Sortierreihenfolge ({@code #3455}).
 *
 * @param layer     logische Render-Ebene (z. B. 0 = Hintergrund, 1 = Welt, 2 = Vordergrund)
 * @param sortOrder sekundäre Sortierordnung innerhalb der Ebene
 */
public record RenderLayer(int layer, int sortOrder) implements Comparable<RenderLayer> {

    @Override
    public int compareTo(RenderLayer other) {
        int cmp = Integer.compare(layer, other.layer);
        return cmp != 0 ? cmp : Integer.compare(sortOrder, other.sortOrder);
    }
}
