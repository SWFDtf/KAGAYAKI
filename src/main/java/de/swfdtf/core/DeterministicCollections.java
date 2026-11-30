package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Fabriken für Collections mit garantierter Iterationsreihenfolge ({@code #2247}).
 *
 * <p>Erzwingt {@link LinkedHashMap}/{@link LinkedHashSet} (Einfügereihenfolge) statt
 * {@code HashMap}/{@code HashSet}, deren Iterationsreihenfolge von Hashcodes, Kapazität und JVM-Version abhängt.</p>
 */
@Deterministic
public final class DeterministicCollections {

    private DeterministicCollections() {
    }

    /**
     * Neue Map in Einfügereihenfolge.
     *
     * @param <K> Schlüsseltyp
     * @param <V> Werttyp
     * @return leere {@link LinkedHashMap}
     */
    public static <K, V> Map<K, V> newMap() {
        return new LinkedHashMap<>();
    }

    /**
     * Kopie einer Map in deren aktueller Iterationsreihenfolge.
     *
     * @param <K>    Schlüsseltyp
     * @param <V>    Werttyp
     * @param source Quelle
     * @return neue {@link LinkedHashMap}
     */
    public static <K, V> Map<K, V> linkedCopy(Map<? extends K, ? extends V> source) {
        return new LinkedHashMap<>(Objects.requireNonNull(source, "source"));
    }

    /**
     * Neues Set in Einfügereihenfolge.
     *
     * @param <E> Elementtyp
     * @return leeres {@link LinkedHashSet}
     */
    public static <E> Set<E> newSet() {
        return new LinkedHashSet<>();
    }

    /**
     * Kopie einer Collection als Set in deren Iterationsreihenfolge.
     *
     * @param <E>    Elementtyp
     * @param source Quelle
     * @return neues {@link LinkedHashSet}
     */
    public static <E> Set<E> linkedCopy(Collection<? extends E> source) {
        return new LinkedHashSet<>(Objects.requireNonNull(source, "source"));
    }

    /**
     * Liefert die Schlüssel einer beliebigen Map in natürlicher Sortierung — sichere Iteration auch über
     * {@code HashMap}-Instanzen fremder APIs.
     *
     * @param <K> Schlüsseltyp
     * @param map Quelle
     * @return sortierte Schlüsselliste
     */
    public static <K extends Comparable<? super K>> List<K> sortedKeys(Map<K, ?> map) {
        List<K> keys = new ArrayList<>(Objects.requireNonNull(map, "map").keySet());
        keys.sort(null);
        return keys;
    }
}
