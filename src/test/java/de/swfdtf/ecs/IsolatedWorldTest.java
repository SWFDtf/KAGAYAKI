package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der deterministischen Multi-World-Isolation ({@code #3451}).
 */
class IsolatedWorldTest {

    private static final int TICKS = 400;
    private static final double DT = 1.0 / 60.0;
    private static final String[] NAMES = {"main", "minigame", "uiPreview", "backgroundSim"};
    private static final int[] ENTITIES = {4000, 1500, 300, 8000};
    /** Einmalig im Test-Thread geholt: {@code ManagementFactory.getThreadMXBean()} ist selbst synchronisiert. */
    private static final ThreadMXBean PROBE = ManagementFactory.getThreadMXBean();

    /** Gemeinsame Ressource je Welt (eigene Instanz, eigener RW-Lock). */
    static final class Gravity {
        float value;

        Gravity(float value) {
            this.value = value;
        }
    }

    /**
     * Akzeptanz {@code #3451}: Paralleler Tick von 4 isolierten Welten zeigt 0 Cross-Talk (bitgleich zum isolierten
     * Einzellauf, fremde Handles werden abgelehnt) und 0 gemeinsame Locks (disjunkte Lock-Inventare, keine
     * Blockier-/Warte-Ereignisse der Welt-Threads in den Ticks 1..N-1).
     */
    @Test
    void fourIsolatedWorldsTickInParallelWithZeroCrossTalkAndZeroSharedLocks() {
        float[][] reference = new float[NAMES.length][];
        for (int w = 0; w < NAMES.length; w++) {
            try (IsolatedWorld solo = build(w, null)) {
                for (int t = 0; t < TICKS; t++) {
                    solo.tick(DT);
                }
                reference[w] = positions(solo.world());
            }
        }

        if (PROBE.isThreadContentionMonitoringSupported()) {
            PROBE.setThreadContentionMonitoringEnabled(true);
        }
        PROBE.getThreadInfo(Thread.currentThread().threadId()); // Probe-Pfad im Test-Thread vorwärmen
        long[][] syncEvents = new long[NAMES.length][];
        IsolatedWorld[] worlds = new IsolatedWorld[NAMES.length];
        try {
            for (int w = 0; w < NAMES.length; w++) {
                worlds[w] = build(w, syncEvents);
            }
            IsolatedWorld.tickParallel(DT, TICKS, worlds);

            for (int w = 0; w < NAMES.length; w++) {
                IsolatedWorld world = worlds[w];
                assertEquals(TICKS, world.ticks());
                assertArrayEquals(reference[w], positions(world.world()), NAMES[w] + ": 0 Cross-Talk");
                for (long handle : world.world().aliveEntities()) {
                    assertTrue(world.owns(handle));
                    for (IsolatedWorld other : worlds) {
                        if (other != world) {
                            assertFalse(other.world().isAlive(handle), "fremder ID-Raum");
                        }
                    }
                }
                long[] events = syncEvents[w];
                assertEquals(0L, events[0], NAMES[w] + ": blockiert auf Monitor");
                assertEquals(0L, events[1], NAMES[w] + ": gewartet (Lock/park)");
            }
            long foreign = worlds[0].world().aliveEntities()[0];
            ComponentType health = worlds[1].world().componentType("Health");
            assertThrows(IllegalArgumentException.class, () -> worlds[1].world().addComponent(foreign, health));
            assertFalse(worlds[1].world().despawn(foreign));
            assertTrue(worlds[0].world().isAlive(foreign));

            // 0 gemeinsame Locks: Lock-Inventare (Lock/ReadWriteLock/Monitor-Objekte inkl. statischer Felder)
            // der vier Welten sind paarweise disjunkt.
            List<Set<Object>> inventories = new ArrayList<>();
            for (IsolatedWorld world : worlds) {
                Set<Object> locks = lockInventory(world);
                assertFalse(locks.isEmpty(), "Inventar gefunden für " + world.name());
                inventories.add(locks);
            }
            for (int a = 0; a < inventories.size(); a++) {
                for (int b = a + 1; b < inventories.size(); b++) {
                    Set<Object> shared = Collections.newSetFromMap(new IdentityHashMap<>());
                    shared.addAll(inventories.get(a));
                    shared.retainAll(inventories.get(b));
                    assertTrue(shared.isEmpty(), NAMES[a] + "/" + NAMES[b] + " teilen Locks: " + shared);
                }
            }
        } finally {
            for (IsolatedWorld world : worlds) {
                if (world != null) {
                    world.close();
                }
            }
        }
    }

    @Test
    void idSpacesMustBeUnique() {
        try (IsolatedWorld a = new IsolatedWorld("a", 3, 16); IsolatedWorld b = new IsolatedWorld("b", 3, 16)) {
            assertThrows(IllegalArgumentException.class, () -> IsolatedWorld.tickParallel(DT, 1, a, b));
            assertThrows(IllegalArgumentException.class, () -> new IsolatedWorld("c", 0, 16));
            assertEquals(3, EntityHandle.flags(a.world().spawn()));
        }
    }

    /** Baut Welt {@code w} mit eigener Szene; {@code syncEvents} misst Blockier-/Warte-Ereignisse im Welt-Thread. */
    private static IsolatedWorld build(int w, long[][] syncEvents) {
        IsolatedWorld iso = new IsolatedWorld(NAMES[w], w + 1, 1 << 14);
        EcsWorld world = iso.world();
        ComponentType position = world.floatComponent("Position", 2);
        ComponentType velocity = world.floatComponent("Velocity", 2);
        world.component("Health", 4);
        world.resources().insert(Gravity.class, new Gravity(-9.81f * (w + 1)));
        for (int i = 0; i < ENTITIES[w]; i++) {
            long e = world.spawn(position, velocity);
            world.setFloat(e, velocity, 0, (i % 17) * 0.25f + w);
            world.setFloat(e, velocity, 1, (i % 5) * 0.5f);
        }
        long mask = ComponentType.maskOf(position, velocity);
        long[] before = new long[2];
        long[] sums = new long[2];
        PhasePipeline pipeline = iso.pipeline();
        if (syncEvents != null) {
            pipeline.add(SystemPhase.INPUT, system("probeStart", () -> {
                ThreadInfo info = PROBE.getThreadInfo(Thread.currentThread().threadId());
                before[0] = info.getBlockedCount();
                before[1] = info.getWaitedCount();
            }), Set.of(), Set.of("probe"));
        }
        pipeline.add(SystemPhase.FIXED_UPDATE, system("gravity", () -> {
            float g;
            try (ResourceRegistry.Guard<Gravity> guard = world.resources().read(Gravity.class)) {
                g = guard.get().value;
            }
            float dv = (float) (g * DT);
            world.forEachChunk(mask, chunk -> {
                float[] v = chunk.floatColumnForWrite(velocity);
                for (int r = 0; r < chunk.size(); r++) {
                    v[r * 2 + 1] += dv;
                }
            });
        }), Set.of(SystemScheduler.resourceKey(Gravity.class)), Set.of("Velocity"));
        pipeline.add(SystemPhase.LOGIC, system("integrate", () -> world.forEachChunk(mask, chunk -> {
            float[] p = chunk.floatColumnForWrite(position);
            float[] v = chunk.floatColumn(velocity);
            for (int r = 0; r < chunk.size() * 2; r++) {
                p[r] += (float) (v[r] * DT);
            }
        })), Set.of("Velocity"), Set.of("Position"));
        pipeline.add(SystemPhase.CLEANUP, system("bounce", () -> world.forEachChunk(mask, chunk -> {
            float[] p = chunk.floatColumnForWrite(position);
            float[] v = chunk.floatColumnForWrite(velocity);
            for (int r = 0; r < chunk.size(); r++) {
                if (p[r * 2 + 1] < -50f) {
                    p[r * 2 + 1] = -50f;
                    v[r * 2 + 1] = -v[r * 2 + 1] * 0.5f;
                }
            }
        })), Set.of(), Set.of("Position", "Velocity"));
        if (syncEvents != null) {
            pipeline.add(SystemPhase.CLEANUP, system("probeEnd", () -> {
                ThreadInfo info = PROBE.getThreadInfo(Thread.currentThread().threadId());
                // Ab Tick 1: der erste Tick eines frischen Threads enthält JVM-internes Linking/Klassen-Init.
                if (iso.ticks() >= 1) {
                    sums[0] += info.getBlockedCount() - before[0];
                    sums[1] += info.getWaitedCount() - before[1];
                }
                if (iso.ticks() == TICKS - 1) {
                    syncEvents[w] = sums.clone();
                }
            }), Set.of(), Set.of("probe"));
        }
        return iso;
    }

    private static float[] positions(EcsWorld world) {
        ComponentType position = world.componentType("Position");
        long[] alive = world.aliveEntities();
        float[] out = new float[alive.length * 2];
        for (int i = 0; i < alive.length; i++) {
            out[i * 2] = world.getFloat(alive[i], position, 0);
            out[i * 2 + 1] = world.getFloat(alive[i], position, 1);
        }
        return out;
    }

    /**
     * Sammelt alle von einer Welt erreichbaren Lock-Objekte: {@link Lock}/{@link ReadWriteLock}-Instanzen und
     * Objekte, deren Klasse {@code synchronized}-Methoden besitzt (Monitor). Durchlaufen werden Instanz- und
     * statische Felder aller {@code de.swfdtf}-Klassen, Arrays und JDK-Collections.
     */
    private static Set<Object> lockInventory(IsolatedWorld root) {
        Set<Object> locks = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Class<?>> staticsSeen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Object> queue = new ArrayList<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            Object o = queue.remove(queue.size() - 1);
            if (o == null || o instanceof Class<?> || !seen.add(o)) {
                continue;
            }
            Class<?> c = o.getClass();
            if (o instanceof Lock || o instanceof ReadWriteLock || hasSynchronizedMethod(c)) {
                locks.add(o);
            }
            if (o instanceof ReadWriteLock || o instanceof Lock || o instanceof ThreadLocal<?>) {
                continue;
            }
            if (c.isArray()) {
                if (!c.getComponentType().isPrimitive()) {
                    for (int i = 0; i < Array.getLength(o); i++) {
                        queue.add(Array.get(o, i));
                    }
                }
            } else if (o instanceof Map<?, ?> map) {
                queue.addAll(map.keySet());
                queue.addAll(map.values());
            } else if (o instanceof Iterable<?> it && !c.getName().startsWith("de.swfdtf")) {
                it.forEach(queue::add);
            } else if (c.getName().startsWith("de.swfdtf")) {
                for (Class<?> k = c; k != null && k.getName().startsWith("de.swfdtf"); k = k.getSuperclass()) {
                    boolean statics = staticsSeen.add(k);
                    for (Field f : k.getDeclaredFields()) {
                        boolean isStatic = Modifier.isStatic(f.getModifiers());
                        if (f.getType().isPrimitive() || (isStatic && !statics)) {
                            continue;
                        }
                        try {
                            f.setAccessible(true);
                            queue.add(f.get(isStatic ? null : o));
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            // nicht zugängliches Feld (versteckte Klasse) — überspringen
                        }
                    }
                }
            }
        }
        return locks;
    }

    private static boolean hasSynchronizedMethod(Class<?> c) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            if (!k.getName().startsWith("de.swfdtf")) {
                continue;
            }
            for (Method m : k.getDeclaredMethods()) {
                if (Modifier.isSynchronized(m.getModifiers()) && !Modifier.isStatic(m.getModifiers())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static EcsSystem system(String name, Runnable body) {
        return new EcsSystem() {
            @Override
            public void update(EcsWorld world, double deltaSeconds) {
                body.run();
            }

            @Override
            public String name() {
                return name;
            }
        };
    }
}
