package de.swfdtf.ecs;

/**
 * Ein ECS-System, das pro Tick über Komponenten-Chunks einer {@link EcsWorld} iteriert ({@code #3424}).
 *
 * <p>Komponentenzugriffe werden per {@link Read}/{@link Write} an der Klasse oder programmatisch über
 * {@link SystemScheduler#add(EcsSystem, java.util.Set, java.util.Set)} deklariert.</p>
 */
@FunctionalInterface
public interface EcsSystem {

    /**
     * Führt das System für einen Tick aus.
     *
     * @param world        Welt
     * @param deltaSeconds Zeitschritt in Sekunden
     */
    void update(EcsWorld world, double deltaSeconds);

    /**
     * Liefert den eindeutigen Namen des Systems im Scheduler.
     *
     * @return Name, standardmäßig der einfache Klassenname
     */
    default String name() {
        return getClass().getSimpleName();
    }
}
