package de.swfdtf.ecs;

import java.util.Arrays;

/**
 * Deferred-Kommandopuffer eines einzelnen Workers für strukturelle ECS-Mutationen ({@code #3427}).
 *
 * <p>Jeder Puffer gehört genau einem Worker-Thread (Single-Writer) und benötigt daher weder Locks noch CAS.
 * Kommandos werden als {@code long}-Tripel in einem wachsenden Array kodiert. {@link #spawn(long)} liefert
 * ein vorläufiges Handle mit {@link EntityHandle#FLAG_DEFERRED} (Index = lokale Spawn-Nummer, Generation =
 * Worker-ID), das in späteren Kommandos desselben Puffers verwendet werden darf und beim Flush durch das
 * echte Handle ersetzt wird.</p>
 */
public final class CommandBuffer {

    private static final long OP_SPAWN = 1;
    private static final long OP_DESPAWN = 2;
    private static final long OP_ADD = 3;
    private static final long OP_REMOVE = 4;
    private static final int STRIDE = 3;
    private static final int INITIAL_COMMANDS = 64;

    private final int workerId;
    private long[] commands = new long[INITIAL_COMMANDS * STRIDE];
    private int length;
    private int deferredSpawns;

    CommandBuffer(int workerId) {
        if (workerId < 0 || workerId > EntityHandle.MAX_GENERATION) {
            throw new IllegalArgumentException("workerId out of range");
        }
        this.workerId = workerId;
    }

    /**
     * Liefert die Worker-ID dieses Puffers.
     *
     * @return Worker-ID
     */
    public int workerId() {
        return workerId;
    }

    /**
     * Zeichnet das Erzeugen einer Entity mit den angegebenen Komponenten auf.
     *
     * @param types Komponententypen
     * @return vorläufiges Handle (nur in diesem Puffer gültig)
     */
    public long spawn(ComponentType... types) {
        return spawn(ComponentType.maskOf(types));
    }

    /**
     * Zeichnet das Erzeugen einer Entity mit Archetype-Maske auf.
     *
     * @param mask Archetype-Maske
     * @return vorläufiges Handle (nur in diesem Puffer gültig)
     */
    public long spawn(long mask) {
        long deferred = EntityHandle.pack(deferredSpawns++, workerId, EntityHandle.FLAG_DEFERRED);
        record(OP_SPAWN, deferred, mask);
        return deferred;
    }

    /**
     * Zeichnet das Zerstören einer Entity auf.
     *
     * @param handle echtes oder vorläufiges Handle
     */
    public void despawn(long handle) {
        record(OP_DESPAWN, checkHandle(handle), 0L);
    }

    /**
     * Zeichnet das Hinzufügen einer Komponente auf.
     *
     * @param handle echtes oder vorläufiges Handle
     * @param type   Komponententyp
     */
    public void addComponent(long handle, ComponentType type) {
        record(OP_ADD, checkHandle(handle), type.id());
    }

    /**
     * Zeichnet das Entfernen einer Komponente auf.
     *
     * @param handle echtes oder vorläufiges Handle
     * @param type   Komponententyp
     */
    public void removeComponent(long handle, ComponentType type) {
        record(OP_REMOVE, checkHandle(handle), type.id());
    }

    /**
     * Liefert die Anzahl aufgezeichneter Kommandos.
     *
     * @return Kommandoanzahl
     */
    public int commandCount() {
        return length / STRIDE;
    }

    /**
     * Prüft, ob keine Kommandos vorliegen.
     *
     * @return {@code true}, wenn leer
     */
    public boolean isEmpty() {
        return length == 0;
    }

    /**
     * Verwirft alle Kommandos.
     */
    public void clear() {
        length = 0;
        deferredSpawns = 0;
    }

    /**
     * Spielt alle Kommandos in Aufzeichnungsreihenfolge auf die Welt ab und leert den Puffer.
     *
     * @param world Zielwelt
     * @param spawnedOut Ziel für die echten Handles der Spawns (in Spawn-Reihenfolge), darf {@code null} sein
     * @param outOffset  Startposition in {@code spawnedOut}
     * @return Anzahl der Spawns
     */
    int playback(EcsWorld world, long[] spawnedOut, int outOffset) {
        long[] resolved = new long[deferredSpawns];
        int spawned = 0;
        for (int i = 0; i < length; i += STRIDE) {
            long op = commands[i];
            long handle = commands[i + 1];
            long arg = commands[i + 2];
            if (op == OP_SPAWN) {
                long real = world.spawnWithMask(arg);
                resolved[EntityHandle.index(handle)] = real;
                if (spawnedOut != null) {
                    spawnedOut[outOffset + spawned] = real;
                }
                spawned++;
                continue;
            }
            long target = EntityHandle.isDeferred(handle) ? resolved[EntityHandle.index(handle)] : handle;
            if (!world.isAlive(target)) {
                continue;
            }
            if (op == OP_DESPAWN) {
                world.despawn(target);
            } else if (op == OP_ADD) {
                world.addComponent(target, world.componentType((int) arg));
            } else if (op == OP_REMOVE) {
                world.removeComponent(target, world.componentType((int) arg));
            }
        }
        clear();
        return spawned;
    }

    int pendingSpawns() {
        return deferredSpawns;
    }

    private long checkHandle(long handle) {
        if (EntityHandle.isDeferred(handle)) {
            if (EntityHandle.generation(handle) != workerId || EntityHandle.index(handle) >= deferredSpawns) {
                throw new IllegalArgumentException("deferred handle belongs to another CommandBuffer: "
                        + EntityHandle.format(handle));
            }
        }
        return handle;
    }

    private void record(long op, long handle, long arg) {
        if (length + STRIDE > commands.length) {
            commands = Arrays.copyOf(commands, commands.length * 2);
        }
        commands[length] = op;
        commands[length + 1] = handle;
        commands[length + 2] = arg;
        length += STRIDE;
    }
}
