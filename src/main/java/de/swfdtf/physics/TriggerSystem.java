package de.swfdtf.physics;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Trigger-Volume-Lebenszyklus ({@code #3638}): erkennt Überlappungen von Körpern mit {@link RigidBody#isTrigger()
 * Trigger}-Körpern und meldet {@code Enter → Stay* → Exit}.
 *
 * <p>Trigger-Körper erzeugen im {@link PhysicsWorld#step(double)} keine Kontakte und lösen keine Impulse auf; sie
 * werden hier ausschließlich geometrisch geprüft (Broadphase-Abfrage, danach exakter GJK-Test). Der Zustand liegt in
 * zwei abwechselnd genutzten Mengen (Double-Buffer, nach Paarschlüssel sortiert, daher deterministische
 * Ereignisreihenfolge): {@link #update()} baut die aktuelle Menge auf und vergleicht sie mit der des Vorschritts.
 * Paare nur im aktuellen Puffer feuern {@code Enter}, Paare in beiden {@code Stay}, Paare nur im Vorschritt
 * {@code Exit}. Wird ein beteiligter Körper entfernt, fehlt das Paar im aktuellen Puffer und feuert genau einmal
 * {@code Exit} — es bleiben keine hängenden {@code Stay}-Ereignisse. Trigger-Trigger-Paare werden nicht gemeldet.
 * Aufruf nach jedem Physik-Schritt.</p>
 */
public final class TriggerSystem {

    private final PhysicsWorld world;
    private final TriggerListener listener;
    private Map<Long, RigidBody[]> previous = new TreeMap<>();
    private Map<Long, RigidBody[]> current = new TreeMap<>();

    /**
     * Erzeugt das System.
     *
     * @param world    Welt, deren Trigger-Körper überwacht werden
     * @param listener Empfänger der Ereignisse
     */
    public TriggerSystem(PhysicsWorld world, TriggerListener listener) {
        this.world = world;
        this.listener = listener;
    }

    /**
     * Anzahl der Paare, die im letzten {@link #update()} überlappten.
     *
     * @return Zahl der aktuell überlappenden Trigger-Paare
     */
    public int overlapCount() {
        return previous.size();
    }

    /**
     * Ermittelt die Überlappungen und feuert die Ereignisse des Schritts (Exit, dann Enter/Stay je Paarschlüssel).
     */
    public void update() {
        current.clear();
        List<RigidBody> bodies = world.bodies();
        RigidBody[] byId = new RigidBody[bodies.isEmpty() ? 0 : bodies.get(bodies.size() - 1).id() + 1];
        for (RigidBody b : bodies) {
            byId[b.id()] = b;
        }
        DynamicAabbTree tree = world.tree();
        for (RigidBody trigger : bodies) {
            if (!trigger.isTrigger()) {
                continue;
            }
            Aabb bounds = trigger.worldBounds();
            SupportFunction triggerSupport = trigger.support();
            tree.query(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ(),
                    proxy -> {
                        RigidBody other = byId[tree.userData(proxy)];
                        if (other != null && other != trigger && !other.isTrigger()
                                && GjkEpa.collide(triggerSupport, other.support()).intersecting()) {
                            long key = ((long) trigger.id() << 32) | other.id();
                            current.put(key, new RigidBody[] {trigger, other});
                        }
                        return true;
                    });
        }
        for (Map.Entry<Long, RigidBody[]> e : previous.entrySet()) {
            if (!current.containsKey(e.getKey())) {
                listener.onTriggerExit(e.getValue()[0], e.getValue()[1]);
            }
        }
        for (Map.Entry<Long, RigidBody[]> e : current.entrySet()) {
            if (previous.containsKey(e.getKey())) {
                listener.onTriggerStay(e.getValue()[0], e.getValue()[1]);
            } else {
                listener.onTriggerEnter(e.getValue()[0], e.getValue()[1]);
            }
        }
        Map<Long, RigidBody[]> swap = previous;
        previous = current;
        current = swap;
    }
}
