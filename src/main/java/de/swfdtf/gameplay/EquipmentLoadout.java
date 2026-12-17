package de.swfdtf.gameplay;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Ausrüstungs-Slots mit Tag-Validierung und automatischer Bindung der Item-Boni an den {@link StatContainer}
 * des Trägers ({@code #4029}).
 *
 * <p>Jeder angelegte Gegenstand erzeugt seine Modifier mit einer eindeutigen Herkunft
 * {@code equip:<SLOT>:<uuid>}, damit {@link StatContainer#removeModifiersFrom(String)} nur diesen Gegenstand
 * entfernt. Scheitert ein Anlegen (falscher Tag, belegter Slot, unbekannter Stat), bleibt der Container unverändert.
 * Nicht thread-sicher.</p>
 */
public final class EquipmentLoadout {

    /**
     * Typisierter Ausrüstungs-Slot; ein Gegenstand muss den Tag {@link #requiredTag()} tragen.
     */
    public enum Slot {
        /** Waffenhand. */
        MAIN_HAND("equip.main_hand"),
        /** Zweithand. */
        OFF_HAND("equip.off_hand"),
        /** Rüstung. */
        ARMOR("equip.armor"),
        /** Accessoire. */
        ACCESSORY("equip.accessory");

        private final String requiredTag;

        Slot(String requiredTag) {
            this.requiredTag = requiredTag;
        }

        /**
         * Liefert den Tag, den ein Gegenstand für diesen Slot tragen muss.
         *
         * @return Tag
         */
        public String requiredTag() {
            return requiredTag;
        }
    }

    /**
     * Ein Stat-Bonus eines Gegenstands; die Herkunft setzt der Loadout selbst.
     *
     * @param stat  Stat-Name im Container
     * @param layer Schicht der Auswertung
     * @param value Wert (Prozentschichten als Bruchteil)
     */
    public record StatBonus(String stat, ModifierLayer layer, double value) {
    }

    private final StatContainer stats;
    private final Function<ItemInstance, List<StatBonus>> resolver;
    private final Map<Slot, ItemInstance> equipped = new EnumMap<>(Slot.class);

    /**
     * Erzeugt einen leeren Loadout.
     *
     * @param stats    Stat-Container des Trägers
     * @param resolver liefert die Boni eines Gegenstands
     */
    public EquipmentLoadout(StatContainer stats, Function<ItemInstance, List<StatBonus>> resolver) {
        this.stats = Objects.requireNonNull(stats, "stats");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    /**
     * Legt einen Gegenstand an und bindet seine Boni an den Container.
     *
     * @param slot Ziel-Slot
     * @param item Gegenstand
     * @return {@code true}, wenn angelegt; {@code false} bei fehlendem Tag oder belegtem Slot
     * @throws IllegalArgumentException wenn ein Bonus einen unbekannten Stat betrifft (vorher geprüft, unverändert)
     */
    public boolean equip(Slot slot, ItemInstance item) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(item, "item");
        if (!item.definition().tags().contains(slot.requiredTag()) || equipped.containsKey(slot)) {
            return false;
        }
        List<StatBonus> bonuses = resolver.apply(item);
        for (StatBonus bonus : bonuses) {
            if (!stats.has(bonus.stat())) {
                throw new IllegalArgumentException("Unbekannter Stat im Bonus: " + bonus.stat());
            }
        }
        String source = source(slot, item);
        for (StatBonus bonus : bonuses) {
            stats.addModifier(bonus.stat(), new StatModifier(source, bonus.layer(), bonus.value()));
        }
        equipped.put(slot, item);
        return true;
    }

    /**
     * Legt einen Gegenstand ab und entfernt genau seine Modifier.
     *
     * @param slot Slot
     * @return abgelegter Gegenstand oder leer, wenn der Slot leer war
     */
    public Optional<ItemInstance> unequip(Slot slot) {
        ItemInstance item = equipped.remove(slot);
        if (item == null) {
            return Optional.empty();
        }
        stats.removeModifiersFrom(source(slot, item));
        return Optional.of(item);
    }

    /**
     * Liefert den Gegenstand eines Slots.
     *
     * @param slot Slot
     * @return Gegenstand oder leer
     */
    public Optional<ItemInstance> item(Slot slot) {
        return Optional.ofNullable(equipped.get(slot));
    }

    /**
     * Liefert alle angelegten Gegenstände in Slot-Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<ItemInstance> equippedItems() {
        return List.copyOf(equipped.values());
    }

    private static String source(Slot slot, ItemInstance item) {
        return "equip:" + slot.name() + ":" + item.uuid();
    }
}
