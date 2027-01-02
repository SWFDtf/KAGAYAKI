package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für reaktive Komponenten-Observer ({@code OnAdd}, {@code OnRemove}, {@code OnSet}) ({@code #3456}).
 */
class ReactiveObserverTest {

    /**
     * Akzeptanz {@code #3456}: {@code OnRemove<AudioEmitter>} feuert deterministisch beim {@code despawn()} vor
     * Freigabe der Komponentendaten (sowohl bei Swap-Back in der Mitte als auch bei Chunk-Rückgabe der letzten
     * Entity).
     */
    @Test
    void onRemoveAudioEmitterFiresDeterministicallyOnDespawnBeforeComponentDataIsReleased() {
        try (EcsWorld world = new EcsWorld(1_024)) {
            ComponentType transform = world.floatComponent("Transform", 3);
            ComponentType audioEmitter = world.component("AudioEmitter", 8); // int sourceId + float gain

            List<String> events = new ArrayList<>();
            List<Integer> cleanedSourceIds = new ArrayList<>();

            world.onRemove(audioEmitter, (w, entity, type, chunk, row) -> {
                assertTrue(w.isAlive(entity), "entity must still be alive during OnRemove");
                assertTrue(w.hasComponent(entity, audioEmitter), "component must still be present during OnRemove");
                int sourceId = chunk.getInt(audioEmitter, row, 0);
                float gain = chunk.getFloat(audioEmitter, row, 1);
                cleanedSourceIds.add(sourceId);
                events.add("first:" + sourceId + ":" + Math.round(gain * 100));
            });
            world.onRemove(audioEmitter, (w, entity, type, chunk, row) -> {
                int sourceId = chunk.getInt(audioEmitter, row, 0);
                events.add("second:" + sourceId);
            });

            int count = 10;
            long[] entities = new long[count];
            for (int i = 0; i < count; i++) {
                long e = world.spawn(transform, audioEmitter);
                entities[i] = e;
                world.setInt(e, audioEmitter, 0, 1000 + i);
                world.setFloat(e, audioEmitter, 1, (i + 1) * 0.1f);
            }

            // 1. Erstes Entity (Zeile 0) despawnen -> Swap-Back darf Daten nicht vor OnRemove überschreiben.
            assertTrue(world.despawn(entities[0]));
            assertFalse(world.isAlive(entities[0]));

            // 2. Mittleres Entity despawnen.
            assertTrue(world.despawn(entities[5]));
            assertFalse(world.isAlive(entities[5]));

            // 3. Alle übrigen Entities bis zum letzten (Chunk-Freigabe an OffHeapBlockPool) despawnen.
            for (int i = 1; i < count; i++) {
                if (i != 5) {
                    assertTrue(world.despawn(entities[i]));
                }
            }
            assertEquals(0, world.entityCount());

            // Deterministische Reihenfolge und vollständige, intakte Daten vor Freigabe.
            assertEquals(List.of(1000, 1005, 1001, 1002, 1003, 1004, 1006, 1007, 1008, 1009), cleanedSourceIds);
            assertEquals("first:1000:10", events.get(0));
            assertEquals("second:1000", events.get(1));
            assertEquals("first:1005:60", events.get(2));
            assertEquals("second:1005", events.get(3));
            assertEquals("first:1009:100", events.get(events.size() - 2));
            assertEquals("second:1009", events.get(events.size() - 1));
        }
    }

    @Test
    void onAddOnSetAndOnRemoveCoverFullLifecycleIncludingCommandBufferAndPrefab() {
        try (EcsWorld world = new EcsWorld(512)) {
            ComponentType gpuMesh = world.component("GpuMesh", 8);
            ComponentType pos = world.floatComponent("Position", 2);

            AtomicInteger nextBufferId = new AtomicInteger(100);
            List<String> log = new ArrayList<>();

            ObserverHandle addHandle = world.onAdd(gpuMesh, (w, entity, type, chunk, row) -> {
                int existing = chunk.getInt(gpuMesh, row, 0);
                if (existing == 0) {
                    int id = nextBufferId.incrementAndGet();
                    chunk.memory().putInt(chunk.columnOffset(gpuMesh) + row * gpuMesh.sizeBytes(), id);
                    log.add("add:" + id);
                } else {
                    log.add("add-prefab:" + existing);
                }
            });
            ObserverHandle setHandle = world.onSet(gpuMesh, (w, entity, type, chunk, row) ->
                    log.add("set:" + chunk.getInt(gpuMesh, row, 0) + ":" + chunk.getInt(gpuMesh, row, 1)));
            ObserverHandle removeHandle = world.onRemove(gpuMesh, (w, entity, type, chunk, row) ->
                    log.add("remove:" + chunk.getInt(gpuMesh, row, 0)));

            // 1. spawn -> OnAdd allokiert GPU-Buffer-ID 101.
            long e1 = world.spawn(pos, gpuMesh);
            assertEquals(101, world.getInt(e1, gpuMesh, 0));

            // 2. setInt -> OnSet feuert mit neuem Wert.
            world.setInt(e1, gpuMesh, 1, 7);

            // 3. addComponent -> OnAdd allokiert GPU-Buffer-ID 102.
            long e2 = world.spawn(pos);
            world.addComponent(e2, gpuMesh);
            assertEquals(102, world.getInt(e2, gpuMesh, 0));

            // 4. removeComponent -> OnRemove sieht noch ID 102 vor Migration.
            world.removeComponent(e2, gpuMesh);
            assertFalse(world.hasComponent(e2, gpuMesh));

            // 5. CommandBuffer-Flush -> OnAdd feuert beim Sync-Point.
            CommandBufferSet buffers = new CommandBufferSet(1);
            buffers.forWorker(0).spawn(gpuMesh);
            long[] flushed = buffers.flush(world);
            assertEquals(103, world.getInt(flushed[0], gpuMesh, 0));

            // 6. Prefab-Instanziierung -> OnAdd sieht bereits geklonte Komponentendaten.
            Prefab prefab = Prefab.capture(world, new long[] {e1});
            long[] cloned = world.instantiate(prefab);
            assertEquals(101, world.getInt(cloned[0], gpuMesh, 0));

            // 7. Explizites notifySet nach direktem Speicherzugriff.
            world.notifySet(e1, gpuMesh);

            assertEquals(List.of(
                    "add:101",
                    "set:101:7",
                    "add:102",
                    "remove:102",
                    "add:103",
                    "add-prefab:101",
                    "set:101:7"
            ), log);

            // Abmelden stoppt weitere Benachrichtigungen.
            addHandle.close();
            setHandle.close();
            removeHandle.close();
            assertFalse(addHandle.isActive());

            int before = log.size();
            long e3 = world.spawn(gpuMesh);
            world.setInt(e3, gpuMesh, 0, 999);
            world.despawn(e3);
            assertEquals(before, log.size());
        }
    }
}
