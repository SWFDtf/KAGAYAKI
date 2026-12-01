package de.swfdtf.ecs;

import java.util.ArrayList;
import java.util.List;

/**
 * Typisierter, beim Start kompilierter Query-Deskriptor mit den Filtern {@code All}, {@code Any}, {@code None} und
 * {@code Changed} als vorberechnete 64-Bit-Masken ({@code #3430}, {@code #3431}).
 *
 * <p>{@code Changed<T>} impliziert {@code All<T>}: ein Changed-Typ wird automatisch in {@link #all()} aufgenommen.
 * {@link #changedTypes()} hält die Changed-Typen als Array, damit die Frame-Iteration keine Maske zerlegen muss.</p>
 *
 * @param all          Bits, die ein Archetype vollständig enthalten muss
 * @param any          Bits, von denen ein Archetype mindestens eines enthalten muss ({@code 0} = keine Bedingung)
 * @param none         Bits, die ein Archetype nicht enthalten darf
 * @param changedTypes Typen mit {@code Changed<T>}-Filter
 */
public record QueryDescriptor(long all, long any, long none, ComponentType[] changedTypes) {

    /**
     * Validiert den Deskriptor und übernimmt die Changed-Typen in {@code all}.
     *
     * @param all          All-Maske
     * @param any          Any-Maske
     * @param none         None-Maske
     * @param changedTypes Changed-Typen
     * @throws IllegalArgumentException wenn {@code none} mit {@code all} überlappt
     */
    public QueryDescriptor {
        changedTypes = changedTypes == null ? new ComponentType[0] : changedTypes.clone();
        for (ComponentType type : changedTypes) {
            all |= type.bit();
        }
        if ((all & none) != 0) {
            throw new IllegalArgumentException("none mask overlaps all mask");
        }
    }

    /**
     * Liefert die Changed-Typen (Kopie).
     *
     * @return Changed-Typen
     */
    @Override
    public ComponentType[] changedTypes() {
        return changedTypes.clone();
    }

    /**
     * Prüft, ob ein Archetype mit Maske {@code mask} den Filtern genügt.
     *
     * @param mask Archetype-Maske
     * @return {@code true}, wenn passend
     */
    public boolean matches(long mask) {
        return (mask & all) == all && (mask & none) == 0 && (any == 0 || (mask & any) != 0);
    }

    ComponentType[] changedTypesInternal() {
        return changedTypes;
    }

    /**
     * Startet einen neuen Builder.
     *
     * @return Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder für {@link QueryDescriptor}.
     */
    public static final class Builder {

        private long all;
        private long any;
        private long none;
        private final List<ComponentType> changed = new ArrayList<>();

        private Builder() {
        }

        /**
         * Fügt {@code All}-Typen hinzu.
         *
         * @param types Typen
         * @return dieser Builder
         */
        public Builder all(ComponentType... types) {
            all |= ComponentType.maskOf(types);
            return this;
        }

        /**
         * Fügt {@code Any}-Typen hinzu.
         *
         * @param types Typen
         * @return dieser Builder
         */
        public Builder any(ComponentType... types) {
            any |= ComponentType.maskOf(types);
            return this;
        }

        /**
         * Fügt {@code None}-Typen hinzu.
         *
         * @param types Typen
         * @return dieser Builder
         */
        public Builder none(ComponentType... types) {
            none |= ComponentType.maskOf(types);
            return this;
        }

        /**
         * Fügt {@code Changed<T>}-Typen hinzu (implizit auch {@code All}).
         *
         * @param types Typen
         * @return dieser Builder
         */
        public Builder changed(ComponentType... types) {
            for (ComponentType type : types) {
                if (!changed.contains(type)) {
                    changed.add(type);
                }
            }
            return this;
        }

        /**
         * Erzeugt den Deskriptor.
         *
         * @return Deskriptor
         * @throws IllegalArgumentException wenn {@code none} mit {@code all} überlappt
         */
        public QueryDescriptor build() {
            return new QueryDescriptor(all, any, none, changed.toArray(new ComponentType[0]));
        }
    }
}
