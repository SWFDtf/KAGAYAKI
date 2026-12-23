package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Sortierung für den Depth-Prepass ({@code #1507}): opake Meshes von vorn nach hinten (Early-Z verwirft die
 * verdeckten Fragmente), danach transparente von hinten nach vorn. Größere Tiefe liegt weiter hinten.
 */
public final class FrontToBackSorter {

    private FrontToBackSorter() {
    }

    /**
     * Sortiert stabil in Zeichenreihenfolge.
     *
     * @param <T> Mesh-Typ
     * @param items Meshes
     * @param depth Tiefe je Mesh
     * @param opaque ob das Mesh vollständig deckt
     * @return neue Liste
     */
    public static <T> List<T> sort(List<T> items, ToDoubleFunction<? super T> depth, Predicate<? super T> opaque) {
        List<T> solid = new ArrayList<>();
        List<T> blended = new ArrayList<>();
        for (T item : items) {
            (opaque.test(item) ? solid : blended).add(item);
        }
        Comparator<T> byDepth = Comparator.comparingDouble(depth);
        solid.sort(byDepth);
        blended.sort(byDepth.reversed());
        solid.addAll(blended);
        return solid;
    }
}
