package de.swfdtf.gameplay;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Crafting-Rezept-Registry mit atomarer Zutaten-Transaktion ({@code #4045}).
 *
 * <p>Zutaten-Schlüssel sind Item-IDs. Ein Schlüssel mit führendem {@code #} ist ein Tag-Platzhalter (z. B.
 * {@code #AnyWood} passt auf jedes Item mit Tag {@code AnyWood}). Ein Craft läuft in einer einzigen
 * {@link InventoryTransaction}: Bestände werden vorab geprüft, die Zutaten atomar entnommen und das Ergebnis eingefügt.
 * Ist kein Platz für das Ergebnis, bleibt das Inventar unverändert. Bei einem Fehlschlag der Erfolgswürfelung sind die
 * Zutaten verbraucht ({@link Recipe#successPermille()}).
 */
public final class RecipeRegistry {

    /** Tag-Präfix für Platzhalter-Zutaten. */
    public static final char TAG_PREFIX = '#';

    /** Ergebnis eines Crafting-Versuchs. */
    public enum Outcome {
        /** Rezept unbekannt. */
        UNKNOWN_RECIPE,
        /** Freischaltbedingung nicht erfüllt. */
        LOCKED,
        /** Zutaten fehlen; Inventar unverändert. */
        MISSING_INGREDIENTS,
        /** Erfolgswürfel verfehlt; Zutaten verbraucht, kein Ergebnis. */
        FAILED_ROLL,
        /** Ergebnis passt nicht ins Inventar; Inventar unverändert. */
        OUTPUT_BLOCKED,
        /** Erfolgreich hergestellt. */
        CRAFTED
    }

    private record Entry(Recipe recipe, String requiredFlag) {
    }

    private final Map<String, Entry> recipes = new HashMap<>();

    /** Erzeugt eine leere Registry. */
    public RecipeRegistry() {
        // Leerer Startzustand.
    }

    /**
     * Registriert ein Rezept.
     *
     * @param recipe       Rezept
     * @param requiredFlag Freischaltflag, das im Craft-Aufruf gesetzt sein muss; {@code null} für frei verfügbar
     */
    public void register(Recipe recipe, String requiredFlag) {
        Objects.requireNonNull(recipe, "recipe");
        if (recipes.putIfAbsent(recipe.id(), new Entry(recipe, requiredFlag)) != null) {
            throw new IllegalArgumentException("Rezept bereits registriert: " + recipe.id());
        }
    }

    /**
     * Führt ein Rezept aus.
     *
     * @param recipeId  Rezept-ID
     * @param inventory Inventar, aus dem Zutaten genommen und in das das Ergebnis gelegt wird
     * @param items     Item-Definitionen für das Ergebnis
     * @param flags     aktive Freischaltflags
     * @param random    Würfel für die Erfolgschance
     * @param ids       UUID-Quelle für das Ergebnis
     * @return Ergebnis des Versuchs
     */
    public Outcome craft(String recipeId, InventoryContainer inventory, ItemRegistry items, Set<String> flags,
                         SeededRandom random, Supplier<UUID> ids) {
        Entry entry = recipes.get(recipeId);
        if (entry == null) {
            return Outcome.UNKNOWN_RECIPE;
        }
        if (entry.requiredFlag() != null && !flags.contains(entry.requiredFlag())) {
            return Outcome.LOCKED;
        }
        Recipe recipe = entry.recipe();
        TreeMap<String, Integer> plan = planConsumption(recipe, inventory.contents());
        if (plan == null) {
            return Outcome.MISSING_INGREDIENTS;
        }
        try (InventoryTransaction tx = inventory.begin()) {
            for (Map.Entry<String, Integer> take : plan.entrySet()) {
                int taken = tx.extract(take.getKey(), take.getValue()).stream().mapToInt(ItemInstance::count).sum();
                if (taken != take.getValue()) {
                    return Outcome.MISSING_INGREDIENTS;
                }
            }
            boolean success = random.nextInt(1000) < recipe.successPermille();
            if (!success) {
                tx.prepare();
                tx.commit();
                return Outcome.FAILED_ROLL;
            }
            ItemDefinition definition = items.get(recipe.outputId());
            if (definition == null) {
                throw new IllegalArgumentException("Unbekanntes Ergebnis-Item: " + recipe.outputId());
            }
            if (!tx.insert(ItemInstance.of(ids.get(), definition, recipe.outputCount())) || !tx.prepare()) {
                return Outcome.OUTPUT_BLOCKED;
            }
            tx.commit();
            return Outcome.CRAFTED;
        }
    }

    /**
     * Ermittelt die konkreten Item-IDs und Mengen, die für die Zutaten verbraucht werden. Tag-Platzhalter greifen
     * in aufsteigender Item-ID-Reihenfolge.
     *
     * @return Verbrauchsplan oder {@code null}, wenn Zutaten fehlen
     */
    private static TreeMap<String, Integer> planConsumption(Recipe recipe, List<ItemInstance> contents) {
        Map<String, Integer> available = new TreeMap<>();
        Map<String, ItemDefinition> definitions = new HashMap<>();
        for (ItemInstance stack : contents) {
            available.merge(stack.definition().id(), stack.count(), Integer::sum);
            definitions.put(stack.definition().id(), stack.definition());
        }
        TreeMap<String, Integer> plan = new TreeMap<>();
        for (Map.Entry<String, Integer> input : recipe.inputs().entrySet()) {
            int remaining = input.getValue();
            String key = input.getKey();
            if (key.charAt(0) == TAG_PREFIX) {
                String tag = key.substring(1);
                for (Map.Entry<String, Integer> candidate : available.entrySet()) {
                    if (remaining == 0) {
                        break;
                    }
                    if (candidate.getValue() > 0 && definitions.get(candidate.getKey()).hasTag(tag)) {
                        int use = Math.min(candidate.getValue(), remaining);
                        candidate.setValue(candidate.getValue() - use);
                        plan.merge(candidate.getKey(), use, Integer::sum);
                        remaining -= use;
                    }
                }
            } else {
                int have = available.getOrDefault(key, 0);
                int use = Math.min(have, remaining);
                available.put(key, have - use);
                plan.merge(key, use, Integer::sum);
                remaining -= use;
            }
            if (remaining > 0) {
                return null;
            }
        }
        return plan;
    }
}
