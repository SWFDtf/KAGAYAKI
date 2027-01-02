package de.swfdtf.ecs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Extrahiert Instanced-Draw-Calls direkt aus Shared-Component-gruppierten Chunks ({@code #3455}).
 *
 * <p>Da Entities mit identischem {@link MeshMaterialKey} und {@link RenderLayer} automatisch in denselben
 * Archetypes und Chunks liegen, entsteht pro eindeutiger {@code (RenderLayer, MeshMaterialKey)}-Gruppe genau ein
 * instanziierter Draw-Call ({@link DrawCall}) — deterministisch nach {@link RenderLayer} und {@link MeshMaterialKey}
 * sortiert, ohne einzelne Entities umzusortieren.</p>
 */
public final class InstancedBatchCollector {

    private static final Comparator<BatchKey> BATCH_ORDER = (a, b) -> {
        int layerCmp = compareNullable(a.layer, b.layer);
        return layerCmp != 0 ? layerCmp : a.meshMaterial.compareTo(b.meshMaterial);
    };

    /**
     * Empfänger der erzeugten Instanced-Draw-Calls.
     */
    @FunctionalInterface
    public interface DrawCallSink {

        /**
         * Nimmt einen gebatchten Instanced-Draw-Call entgegen.
         *
         * @param drawCall Draw-Call-Beschreibung inkl. Instanzzahl und Chunks
         */
        void emit(DrawCall drawCall);
    }

    /**
     * Ein einzelner Instanced-Draw-Call für alle Entities mit demselben {@link MeshMaterialKey} (und optional
     * {@link RenderLayer}).
     *
     * @param meshMaterial  Mesh-/Material-Schlüssel
     * @param renderLayer   optionale Render-Ebene (kann {@code null} sein)
     * @param sharedHash    Shared-Component-Hash der Gruppe
     * @param instanceCount Gesamtanzahl Instanzen über alle Chunks dieses Draw-Calls
     * @param chunks        alle zugehörigen Chunks (unveränderlich)
     */
    public record DrawCall(MeshMaterialKey meshMaterial, RenderLayer renderLayer, int sharedHash, int instanceCount,
                           List<ArchetypeChunk> chunks) {

        /**
         * Erzeugt eine unveränderliche Draw-Call-Beschreibung.
         *
         * @param meshMaterial  Mesh-/Material-Schlüssel
         * @param renderLayer   Render-Ebene (darf {@code null} sein)
         * @param sharedHash    Shared-Component-Hash
         * @param instanceCount Instanzanzahl
         * @param chunks        Chunks
         */
        public DrawCall {
            Objects.requireNonNull(meshMaterial, "meshMaterial must not be null");
            chunks = List.copyOf(chunks);
        }

        /**
         * Liefert die Anzahl der Chunks dieses Draw-Calls.
         *
         * @return Chunk-Anzahl
         */
        public int chunkCount() {
            return chunks.size();
        }
    }

    private InstancedBatchCollector() {
    }

    /**
     * Sammelt alle Instanced-Draw-Calls für Entities mit {@code requiredMask} und {@link MeshMaterialKey}.
     *
     * @param world            ECS-Welt
     * @param requiredMask     erforderliche Komponenten-Maske (z. B. Transform)
     * @param meshMaterialType registrierte Shared-Component {@link MeshMaterialKey}
     * @param layerType        optionale Shared-Component {@link RenderLayer} (darf {@code null} sein)
     * @return deterministisch sortierte Liste von Draw-Calls (genau einer je {@code (RenderLayer, MeshMaterialKey)})
     */
    public static List<DrawCall> collect(EcsWorld world, long requiredMask,
                                         SharedComponentType<MeshMaterialKey> meshMaterialType,
                                         SharedComponentType<RenderLayer> layerType) {
        List<DrawCall> result = new ArrayList<>();
        collect(world, requiredMask, meshMaterialType, layerType, result::add);
        return result;
    }

    /**
     * Sammelt alle Instanced-Draw-Calls und übergibt sie in deterministischer Reihenfolge an {@code sink}.
     *
     * @param world            ECS-Welt
     * @param requiredMask     erforderliche Komponenten-Maske
     * @param meshMaterialType registrierte Shared-Component {@link MeshMaterialKey}
     * @param layerType        optionale Shared-Component {@link RenderLayer} (darf {@code null} sein)
     * @param sink             Empfänger der Draw-Calls
     * @return Anzahl erzeugter Draw-Calls
     */
    public static int collect(EcsWorld world, long requiredMask,
                              SharedComponentType<MeshMaterialKey> meshMaterialType,
                              SharedComponentType<RenderLayer> layerType, DrawCallSink sink) {
        Objects.requireNonNull(world, "world must not be null");
        Objects.requireNonNull(meshMaterialType, "meshMaterialType must not be null");
        Objects.requireNonNull(sink, "sink must not be null");
        Map<BatchKey, BatchAccumulator> batches = new LinkedHashMap<>();
        List<Archetype> allArchetypes = world.archetypes();
        for (int a = 0; a < allArchetypes.size(); a++) {
            Archetype archetype = allArchetypes.get(a);
            if ((archetype.mask() & requiredMask) != requiredMask || archetype.chunkCount() == 0) {
                continue;
            }
            MeshMaterialKey mm = archetype.sharedComponent(meshMaterialType);
            if (mm == null) {
                continue;
            }
            RenderLayer layer = layerType == null ? null : archetype.sharedComponent(layerType);
            BatchKey key = new BatchKey(mm, layer);
            BatchAccumulator acc = batches.computeIfAbsent(key,
                    k -> new BatchAccumulator(archetype.sharedComponentHash()));
            for (int c = 0; c < archetype.chunkCount(); c++) {
                ArchetypeChunk chunk = archetype.chunk(c);
                if (chunk.size() > 0) {
                    acc.instanceCount += chunk.size();
                    acc.chunks.add(chunk);
                }
            }
        }
        List<BatchKey> sortedKeys = new ArrayList<>(batches.keySet());
        sortedKeys.sort(BATCH_ORDER);
        int count = 0;
        for (int i = 0; i < sortedKeys.size(); i++) {
            BatchKey key = sortedKeys.get(i);
            BatchAccumulator acc = batches.get(key);
            if (acc.instanceCount > 0) {
                sink.emit(new DrawCall(key.meshMaterial, key.layer, acc.sharedHash, acc.instanceCount, acc.chunks));
                count++;
            }
        }
        return count;
    }

    private static <T extends Comparable<T>> int compareNullable(T a, T b) {
        if (a == b) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }
        return a.compareTo(b);
    }

    private record BatchKey(MeshMaterialKey meshMaterial, RenderLayer layer) {
    }

    private static final class BatchAccumulator {
        private final int sharedHash;
        private int instanceCount;
        private final List<ArchetypeChunk> chunks = new ArrayList<>();

        private BatchAccumulator(int sharedHash) {
            this.sharedHash = sharedHash;
        }
    }
}
