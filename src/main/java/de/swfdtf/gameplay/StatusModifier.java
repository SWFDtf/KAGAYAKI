package de.swfdtf.gameplay;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Temporärer Stat-Modifier ({@code #4033}): wirkt als {@link StatModifier} auf einen Stat, solange seine
 * Laufzeit läuft.
 *
 * @param id       Buff-Kennung; gleiche Kennung betrifft die {@link StackPolicy}
 * @param stat     Name des betroffenen Stats in {@link StatContainer}
 * @param layer    Schicht des Modifiers
 * @param value    Wert des Modifiers (je Stapel)
 * @param duration Laufzeit ({@code > 0}), in {@code unit}
 * @param unit     Zeiteinheit der Laufzeit
 * @param tags     Dispel-Kategorien, unveränderlich
 * @param policy   Stapelregel bei erneuter Anwendung
 */
public record StatusModifier(
        String id,
        String stat,
        ModifierLayer layer,
        double value,
        double duration,
        DurationUnit unit,
        Set<DispelCategory> tags,
        StackPolicy policy) {

    /**
     * Validiert die Parameter und kopiert die Tags.
     *
     * @throws NullPointerException     bei fehlenden Pflichtfeldern
     * @throws IllegalArgumentException wenn die Laufzeit nicht positiv ist
     */
    public StatusModifier {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(layer, "layer");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(policy, "policy");
        if (!(duration > 0)) {
            throw new IllegalArgumentException("duration muss > 0 sein");
        }
        tags = Collections.unmodifiableSet(tags.isEmpty() ? EnumSet.noneOf(DispelCategory.class)
                : EnumSet.copyOf(tags));
    }
}
