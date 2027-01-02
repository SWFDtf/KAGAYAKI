package de.swfdtf.ecs;

/**
 * Reaktiver Event-Hook auf Komponentenebene ({@code #3456}), z. B. für GPU-Buffer-Allokation bei
 * {@link ObserverEvent#ON_ADD} oder Audio-Source-Cleanup bei {@link ObserverEvent#ON_REMOVE}.
 *
 * <p>Bei {@link ObserverEvent#ON_REMOVE} (sowohl {@link EcsWorld#removeComponent} als auch {@link EcsWorld#despawn})
 * zeigt {@code chunk}/{@code row} garantiert noch auf die intakten, unveränderten Komponentendaten vor deren
 * Freigabe oder Swap-Back-Überschreibung.</p>
 */
@FunctionalInterface
public interface ComponentObserver {

    /**
     * Reagiert auf ein Komponenten-Ereignis einer Entity.
     *
     * @param world  betroffene Welt
     * @param entity Handle der Entity
     * @param type   betroffener Komponententyp
     * @param chunk  Chunk der Entity
     * @param row    Zeile der Entity im Chunk
     */
    void onEvent(EcsWorld world, long entity, ComponentType type, ArchetypeChunk chunk, int row);
}
