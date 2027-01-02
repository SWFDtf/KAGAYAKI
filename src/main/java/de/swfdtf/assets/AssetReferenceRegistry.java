package de.swfdtf.assets;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Unterscheidet harte (sofort mitgeladene) und weiche (erst bei Bedarf geladene) Asset-Referenzen
 * ({@code #5689}).
 *
 * <p>Beim Szenenstart werden über {@link #loadScene(AssetGuid, Consumer)} ausschließlich das Wurzel-Asset und
 * transitiv erreichbare {@link Strength#HARD}-Ziele geladen. {@link Strength#SOFT}-Ziele (z. B. ein Bonus-Video)
 * werden weder verfolgt noch vorgeladen, bis {@link #loadSoft(AssetGuid, Consumer)} explizit aufgerufen wird.</p>
 */
public final class AssetReferenceRegistry {

    /** Verbindlichkeit einer Asset-Referenz. */
    public enum Strength {
        /** Zwingend mitzuladende Abhängigkeit. */
        HARD,
        /** Optionale, erst bei explizitem Bedarf zu ladende Referenz. */
        SOFT
    }

    /**
     * Gerichtete Referenz auf ein Ziel-Asset mit Stärke.
     *
     * @param target Ziel-Asset
     * @param strength Referenzstärke ({@link Strength#HARD} oder {@link Strength#SOFT})
     */
    public record AssetReference(AssetGuid target, Strength strength) {

        /**
         * Prüft Pflichtfelder.
         *
         * @param target Ziel-Asset
         * @param strength Referenzstärke
         */
        public AssetReference {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(strength, "strength");
        }
    }

    private final Map<AssetGuid, List<AssetReference>> references = new HashMap<>();

    /** Erzeugt eine leere Referenz-Registry. */
    public AssetReferenceRegistry() {
    }

    /**
     * Registriert eine harte Referenz.
     *
     * @param owner besitzendes Asset
     * @param target zwingend benötigtes Ziel-Asset
     */
    public void addHard(AssetGuid owner, AssetGuid target) {
        add(owner, new AssetReference(target, Strength.HARD));
    }

    /**
     * Registriert eine weiche Referenz.
     *
     * @param owner besitzendes Asset
     * @param target erst bei Bedarf zu ladendes Ziel-Asset
     */
    public void addSoft(AssetGuid owner, AssetGuid target) {
        add(owner, new AssetReference(target, Strength.SOFT));
    }

    /**
     * Registriert eine Referenz.
     *
     * @param owner besitzendes Asset
     * @param reference Referenz
     */
    public void add(AssetGuid owner, AssetReference reference) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(reference, "reference");
        references.computeIfAbsent(owner, ignored -> new ArrayList<>()).add(reference);
    }

    /**
     * Liefert die direkten Referenzen eines Assets.
     *
     * @param owner Asset
     * @return unveränderliche Liste
     */
    public List<AssetReference> directReferences(AssetGuid owner) {
        return List.copyOf(references.getOrDefault(owner, List.of()));
    }

    /**
     * Ermittelt das Wurzel-Asset und alle transitiv über {@link Strength#HARD} erreichbaren Abhängigkeiten.
     * Weiche Referenzen werden übersprungen.
     *
     * @param root Wurzel-Asset (z. B. Szene)
     * @return geordnete, unveränderliche Menge eager zu ladender Assets
     */
    public Set<AssetGuid> resolveEagerSet(AssetGuid root) {
        Objects.requireNonNull(root, "root");
        Set<AssetGuid> eager = new LinkedHashSet<>();
        Deque<AssetGuid> queue = new ArrayDeque<>();
        eager.add(root);
        queue.add(root);
        while (!queue.isEmpty()) {
            AssetGuid current = queue.poll();
            for (AssetReference ref : references.getOrDefault(current, List.of())) {
                if (ref.strength() == Strength.HARD && eager.add(ref.target())) {
                    queue.add(ref.target());
                }
            }
        }
        return Collections.unmodifiableSet(eager);
    }

    /**
     * Lädt eine Szene: ruft {@code loader} für {@code root} und alle transitiven harten Abhängigkeiten auf.
     * Weiche Referenzen werden nicht geladen.
     *
     * @param root Szenen-Asset
     * @param loader Ladefunktion je Asset
     * @return tatsächlich geladene Assets in Ladereihenfolge
     */
    public Set<AssetGuid> loadScene(AssetGuid root, Consumer<AssetGuid> loader) {
        Objects.requireNonNull(loader, "loader");
        Set<AssetGuid> eager = resolveEagerSet(root);
        for (AssetGuid guid : eager) {
            loader.accept(guid);
        }
        return eager;
    }

    /**
     * Lädt eine weiche Referenz (z. B. Bonus-Video) explizit bei Bedarf samt ihrer harten Abhängigkeiten.
     *
     * @param softTarget Ziel der weichen Referenz
     * @param loader Ladefunktion je Asset
     * @return geladene Assets
     */
    public Set<AssetGuid> loadSoft(AssetGuid softTarget, Consumer<AssetGuid> loader) {
        return loadScene(softTarget, loader);
    }
}
