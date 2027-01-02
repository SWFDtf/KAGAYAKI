package de.swfdtf.ecs;

/**
 * Abmelde-Handle für einen registrierten {@link ComponentObserver} ({@code #3456}).
 */
public final class ObserverHandle implements AutoCloseable {

    private final EcsWorld world;
    private final ObserverEvent event;
    private final int componentId;
    private final ComponentObserver observer;
    private boolean active = true;

    ObserverHandle(EcsWorld world, ObserverEvent event, int componentId, ComponentObserver observer) {
        this.world = world;
        this.event = event;
        this.componentId = componentId;
        this.observer = observer;
    }

    /**
     * Prüft, ob der Observer noch registriert ist.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Meldet den Observer ab (idempotent).
     */
    public void unregister() {
        if (active) {
            active = false;
            world.unregisterObserver(event, componentId, observer);
        }
    }

    /**
     * Entspricht {@link #unregister()}.
     */
    @Override
    public void close() {
        unregister();
    }
}
