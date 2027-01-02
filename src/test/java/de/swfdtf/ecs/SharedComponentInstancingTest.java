package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für unveränderliche Shared-Components und automatische Instancing-Gruppierung ({@code #3455}).
 */
class SharedComponentInstancingTest {

    /**
     * Akzeptanz {@code #3455}: Entities mit identischem {@code SharedComponent}-Hash landen im selben Chunk und
     * erzeugen genau einen Instanced-Draw-Call.
     */
    @Test
    void entitiesWithIdenticalSharedComponentHashLandInSameChunkAndEmitSingleInstancedDrawCall() {
        try (EcsWorld world = new EcsWorld(4_096)) {
            ComponentType transform = world.floatComponent("Transform", 3);
            ComponentType velocity = world.floatComponent("Velocity", 2);
            SharedComponentType<MeshMaterialKey> meshMat =
                    world.sharedComponent("MeshMaterialKey", MeshMaterialKey.class);
            SharedComponentType<RenderLayer> renderLayer =
                    world.sharedComponent("RenderLayer", RenderLayer.class);

            long[] groupA = new long[250];
            long[] groupB = new long[150];
            // Verschachtelt spawnen mit jeweils neuen Wert-Instanzen (Gleichheit über Hash/equals, nicht Identität).
            for (int i = 0; i < 250; i++) {
                long a = world.spawn(transform);
                world.setFloat(a, transform, 0, i);
                world.setSharedComponent(a, meshMat, new MeshMaterialKey(1, 10));
                world.setSharedComponent(a, renderLayer, new RenderLayer(0, 5));
                groupA[i] = a;
                if (i < 150) {
                    long b = world.spawn(transform);
                    world.setFloat(b, transform, 0, -i);
                    world.setSharedComponent(b, meshMat, new MeshMaterialKey(2, 20));
                    world.setSharedComponent(b, renderLayer, new RenderLayer(1, 0));
                    groupB[i] = b;
                }
            }

            // Alle 250 Entities der Gruppe A teilen denselben Shared-Hash und liegen im exakt selben Chunk.
            ArchetypeChunk chunkA = world.chunkOf(groupA[0]);
            int hashA = chunkA.sharedComponentHash();
            assertNotEquals(0, hashA);
            assertEquals(250, chunkA.size());
            assertEquals(new MeshMaterialKey(1, 10), chunkA.sharedComponent(meshMat));
            assertEquals(new RenderLayer(0, 5), chunkA.sharedComponent(renderLayer));
            for (long e : groupA) {
                ArchetypeChunk c = world.chunkOf(e);
                assertSame(chunkA, c, "entities with identical SharedComponent hash must land in the same chunk");
                assertEquals(hashA, c.sharedComponentHash());
            }

            // Alle 150 Entities der Gruppe B liegen in einem anderen einzelnen Chunk.
            ArchetypeChunk chunkB = world.chunkOf(groupB[0]);
            assertNotSame(chunkA, chunkB);
            assertEquals(150, chunkB.size());
            for (long e : groupB) {
                assertSame(chunkB, world.chunkOf(e));
            }

            // Instanced-Batch-Extraktion erzeugt genau 1 Instanced-Draw-Call je SharedComponent-Gruppe.
            List<InstancedBatchCollector.DrawCall> calls = InstancedBatchCollector.collect(
                    world, ComponentType.maskOf(transform), meshMat, renderLayer);
            assertEquals(2, calls.size());

            InstancedBatchCollector.DrawCall drawA = calls.get(0);
            assertEquals(new MeshMaterialKey(1, 10), drawA.meshMaterial());
            assertEquals(new RenderLayer(0, 5), drawA.renderLayer());
            assertEquals(hashA, drawA.sharedHash());
            assertEquals(250, drawA.instanceCount());
            assertEquals(1, drawA.chunkCount());
            assertSame(chunkA, drawA.chunks().get(0));

            InstancedBatchCollector.DrawCall drawB = calls.get(1);
            assertEquals(new MeshMaterialKey(2, 20), drawB.meshMaterial());
            assertEquals(new RenderLayer(1, 0), drawB.renderLayer());
            assertEquals(150, drawB.instanceCount());
            assertEquals(1, drawB.chunkCount());

            // Zusätzliche Komponente auf einzelnen Entities derselben Shared-Gruppe erzeugt weiterhin 1 Draw-Call.
            world.addComponent(groupA[0], velocity);
            assertEquals(new MeshMaterialKey(1, 10), world.getSharedComponent(groupA[0], meshMat));
            assertEquals(new RenderLayer(0, 5), world.getSharedComponent(groupA[0], renderLayer));

            List<InstancedBatchCollector.DrawCall> mergedCalls = InstancedBatchCollector.collect(
                    world, ComponentType.maskOf(transform), meshMat, renderLayer);
            assertEquals(2, mergedCalls.size(), "same MeshMaterialKey+RenderLayer still produces 1 draw call");
            assertEquals(250, mergedCalls.get(0).instanceCount());
        }
    }

    @Test
    void changingOrRemovingSharedComponentMigratesChunksAndUpdatesBatches() {
        try (EcsWorld world = new EcsWorld(512)) {
            ComponentType transform = world.floatComponent("Transform", 3);
            SharedComponentType<MeshMaterialKey> meshMat =
                    world.sharedComponent("MeshMaterialKey", MeshMaterialKey.class);
            MeshMaterialKey tree = new MeshMaterialKey(10, 1);
            MeshMaterialKey rock = new MeshMaterialKey(20, 2);

            long e1 = world.spawnShared(meshMat, tree, transform);
            long e2 = world.spawnShared(meshMat, tree, transform);
            long e3 = world.spawnShared(meshMat, rock, transform);
            world.setFloat(e1, transform, 2, 42.0f);

            assertSame(world.chunkOf(e1), world.chunkOf(e2));
            assertFalse(world.setSharedComponent(e1, meshMat, new MeshMaterialKey(10, 1)));
            assertTrue(world.setSharedComponent(e1, meshMat, rock));
            assertSame(world.chunkOf(e1), world.chunkOf(e3));
            assertEquals(42.0f, world.getFloat(e1, transform, 2));

            AtomicInteger treeRows = new AtomicInteger();
            world.forEachSharedChunk(ComponentType.maskOf(transform), meshMat, tree,
                    chunk -> treeRows.addAndGet(chunk.size()));
            assertEquals(1, treeRows.get());
            assertEquals(1, world.sharedArchetypes(meshMat, rock).size());

            assertTrue(world.removeSharedComponent(e1, meshMat));
            assertNull(world.getSharedComponent(e1, meshMat));
            assertFalse(world.removeSharedComponent(e1, meshMat));

            List<InstancedBatchCollector.DrawCall> calls = InstancedBatchCollector.collect(
                    world, ComponentType.maskOf(transform), meshMat, null);
            assertEquals(2, calls.size());
            assertEquals(1, calls.get(0).instanceCount());
            assertEquals(1, calls.get(1).instanceCount());
        }
    }
}
