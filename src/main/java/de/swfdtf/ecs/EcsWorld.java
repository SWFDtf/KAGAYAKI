package de.swfdtf.ecs;

import de.swfdtf.core.JobSystem;
import de.swfdtf.core.OffHeapBlockPool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * ECS-Welt: Entity-Registry, Komponententypen, Archetypes und Off-Heap-Chunks ({@code #3422}–{@code #3427}).
 *
 * <p>Strukturelle Mutationen ({@link #spawn}, {@link #despawn}, {@link #addComponent},
 * {@link #removeComponent}) sind <b>nicht</b> thread-sicher und gehören auf den Haupt-Thread bzw. in den
 * deterministischen Sync-Point eines {@link CommandBufferSet}. Komponenten-Iteration über
 * {@link #forEachChunk(long, Consumer)} ist allokationsfrei und darf von parallelen Systemen mit
 * disjunkten Schreibzugriffen genutzt werden.</p>
 *
 * <p>P1-Welle 7: Add/Remove-Component folgen den gecachten Kanten des Archetype-Graphen ({@code #3429});
 * {@link #query(QueryDescriptor)} liefert inkrementell abonnierte Queries ({@code #3430}); jede Spalte trägt einen
 * Change-Tick-Stempel ({@code #3431}); {@link #sparseTag(String)} speichert flüchtige Tags ohne Archetype-Wechsel
 * ({@code #3428}); {@link #resources()} hält typsichere Singleton-Ressourcen ({@code #3436}).</p>
 */
public final class EcsWorld implements AutoCloseable {

    /** Anzahl Chunks pro Job bei {@link #forEachChunkParallel(long, Consumer, JobSystem)}. */
    public static final int PARALLEL_CHUNK_BATCH = 32;

    private static final int SLAB_BLOCKS = 64;

    private final EntityRegistry registry;
    private final OffHeapBlockPool pool;
    private final Map<String, ComponentType> componentsByName = new LinkedHashMap<>();
    private final ComponentType[] componentsById = new ComponentType[ComponentType.MAX_COMPONENT_TYPES];
    private final Map<Long, Archetype> archetypesByMask = new HashMap<>();
    private final List<Archetype> archetypes = new ArrayList<>();
    private final Archetype[] archetypeOf;
    private final int[] slotOf;
    private final List<EcsQuery> queries = new ArrayList<>();
    private final Map<String, SparseTagStorage> sparseTags = new LinkedHashMap<>();
    private final ResourceRegistry resources = new ResourceRegistry();
    private long changeTick = 1L;
    private boolean closed;
    /** Anzahl Komponenten-Kopiervorgänge zwischen Chunk-Zeilen (Diagnose, {@code #3428}). */
    long componentCopies;
    /** Anzahl Archetype-Auflösungen über die Masken-Map (Diagnose, {@code #3429}). */
    long archetypeLookups;

    /**
     * Erzeugt eine Welt mit {@link EntityRegistry#DEFAULT_CAPACITY} Entity-Slots.
     */
    public EcsWorld() {
        this(EntityRegistry.DEFAULT_CAPACITY);
    }

    /**
     * Erzeugt eine Welt mit fester Entity-Kapazität.
     *
     * @param maxEntities maximale Anzahl Entity-Slots
     * @throws IllegalArgumentException wenn {@code maxEntities < 1}
     */
    public EcsWorld(int maxEntities) {
        this.registry = new EntityRegistry(maxEntities);
        this.pool = new OffHeapBlockPool(ArchetypeChunk.CHUNK_BYTES, ArchetypeChunk.CHUNK_ALIGNMENT, SLAB_BLOCKS);
        this.archetypeOf = new Archetype[maxEntities];
        this.slotOf = new int[maxEntities];
    }

    /**
     * Registriert (oder liefert) einen Komponententyp; IDs werden in Registrierungsreihenfolge vergeben.
     *
     * @param name      eindeutiger Name
     * @param sizeBytes Größe in Bytes
     * @return Komponententyp
     * @throws IllegalArgumentException bei Größenkonflikt mit bestehender Registrierung oder mehr als 64 Typen
     */
    public ComponentType component(String name, int sizeBytes) {
        return register(name, sizeBytes, false);
    }

    /**
     * Registriert (oder liefert) einen reinen {@code float}-Komponententyp, der je Chunk in einer Heap-
     * {@code float[]}-Spalte liegt ({@link ArchetypeChunk#floatColumn(ComponentType)}); für vektorisierbare,
     * allokationsfreie Hot-Loops (z. B. Position/Velocity).
     *
     * @param name       eindeutiger Name
     * @param floatCount Floats je Instanz
     * @return Komponententyp mit {@link ComponentType#floatColumn()}
     * @throws IllegalArgumentException bei Größen-/Speicherkonflikt mit bestehender Registrierung oder mehr als
     *                                  64 Typen
     */
    public ComponentType floatComponent(String name, int floatCount) {
        return register(name, floatCount * Float.BYTES, true);
    }

    private ComponentType register(String name, int sizeBytes, boolean floatColumn) {
        ComponentType existing = componentsByName.get(name);
        if (existing != null) {
            if (existing.sizeBytes() != sizeBytes || existing.floatColumn() != floatColumn) {
                throw new IllegalArgumentException("component " + name + " already registered with size "
                        + existing.sizeBytes() + (existing.floatColumn() ? " (float column)" : ""));
            }
            return existing;
        }
        ComponentType type = new ComponentType(componentsByName.size(), name, sizeBytes, floatColumn);
        componentsByName.put(name, type);
        componentsById[type.id()] = type;
        return type;
    }

    /**
     * Sucht einen registrierten Komponententyp per Name.
     *
     * @param name Name
     * @return Typ oder {@code null}
     */
    public ComponentType componentType(String name) {
        return componentsByName.get(name);
    }

    /**
     * Sucht einen registrierten Komponententyp per ID.
     *
     * @param id Typ-ID
     * @return Typ
     * @throws IllegalArgumentException wenn die ID nicht registriert ist
     */
    public ComponentType componentType(int id) {
        ComponentType type = id >= 0 && id < componentsById.length ? componentsById[id] : null;
        if (type == null) {
            throw new IllegalArgumentException("unknown component id " + id);
        }
        return type;
    }

    /**
     * Erzeugt eine Entity mit den angegebenen (genullten) Komponenten.
     *
     * @param types Komponententypen
     * @return Handle
     */
    public long spawn(ComponentType... types) {
        return spawnWithMask(ComponentType.maskOf(types));
    }

    /**
     * Erzeugt eine Entity mit der Komponenten-Maske {@code mask}.
     *
     * @param mask Archetype-Maske (nur registrierte Typen)
     * @return Handle
     * @throws IllegalArgumentException bei unbekannten Typ-Bits
     */
    public long spawnWithMask(long mask) {
        Archetype archetype = archetype(mask);
        long handle = registry.spawn();
        int index = EntityHandle.index(handle);
        archetypeOf[index] = archetype;
        slotOf[index] = archetype.append(handle);
        return handle;
    }

    /**
     * Zerstört eine Entity.
     *
     * @param handle Handle
     * @return {@code true}, wenn die Entity lebte
     */
    public boolean despawn(long handle) {
        if (!registry.isAlive(handle)) {
            return false;
        }
        int index = EntityHandle.index(handle);
        detach(index);
        archetypeOf[index] = null;
        if (!sparseTags.isEmpty()) {
            for (SparseTagStorage tags : sparseTags.values()) {
                tags.remove(handle);
            }
        }
        return registry.despawn(handle);
    }

    /**
     * Prüft, ob ein Handle lebt.
     *
     * @param handle Handle
     * @return {@code true}, wenn lebendig
     */
    public boolean isAlive(long handle) {
        return registry.isAlive(handle);
    }

    /**
     * Fügt eine (genullte) Komponente hinzu und verschiebt die Entity in den neuen Archetype.
     *
     * @param handle Handle
     * @param type   Komponententyp
     * @return {@code true}, wenn die Komponente neu ist
     * @throws IllegalArgumentException wenn das Handle nicht lebt
     */
    public boolean addComponent(long handle, ComponentType type) {
        Archetype current = requireArchetype(handle);
        if (current.contains(type)) {
            return false;
        }
        Archetype target = current.addEdge(type.id());
        if (target == null) {
            target = archetype(current.mask() | type.bit());
            current.linkAdd(type.id(), target);
        }
        move(handle, current, target);
        return true;
    }

    /**
     * Entfernt eine Komponente und verschiebt die Entity in den neuen Archetype.
     *
     * @param handle Handle
     * @param type   Komponententyp
     * @return {@code true}, wenn die Komponente vorhanden war
     * @throws IllegalArgumentException wenn das Handle nicht lebt
     */
    public boolean removeComponent(long handle, ComponentType type) {
        Archetype current = requireArchetype(handle);
        if (!current.contains(type)) {
            return false;
        }
        Archetype target = current.removeEdge(type.id());
        if (target == null) {
            target = archetype(current.mask() & ~type.bit());
            target.linkAdd(type.id(), current);
        }
        move(handle, current, target);
        return true;
    }

    /**
     * Prüft, ob eine Entity eine Komponente besitzt.
     *
     * @param handle Handle
     * @param type   Komponententyp
     * @return {@code true}, wenn lebendig und Komponente vorhanden
     */
    public boolean hasComponent(long handle, ComponentType type) {
        return registry.isAlive(handle) && archetypeOf[EntityHandle.index(handle)].contains(type);
    }

    /**
     * Liefert die Archetype-Maske einer Entity.
     *
     * @param handle Handle
     * @return Maske
     * @throws IllegalArgumentException wenn das Handle nicht lebt
     */
    public long archetypeMask(long handle) {
        return requireArchetype(handle).mask();
    }

    /**
     * Liest ein {@code float}-Feld einer Komponente.
     *
     * @param handle     Handle
     * @param type       Komponententyp
     * @param floatIndex Float-Index innerhalb der Komponente
     * @return Wert
     */
    public float getFloat(long handle, ComponentType type, int floatIndex) {
        Archetype archetype = requireArchetype(handle);
        int slot = slotOf[EntityHandle.index(handle)];
        return archetype.chunkOfSlot(slot).getFloat(type, slot % archetype.chunkCapacity(), floatIndex);
    }

    /**
     * Schreibt ein {@code float}-Feld einer Komponente.
     *
     * @param handle     Handle
     * @param type       Komponententyp
     * @param floatIndex Float-Index innerhalb der Komponente
     * @param value      Wert
     */
    public void setFloat(long handle, ComponentType type, int floatIndex, float value) {
        Archetype archetype = requireArchetype(handle);
        int slot = slotOf[EntityHandle.index(handle)];
        archetype.chunkOfSlot(slot).setFloat(type, slot % archetype.chunkCapacity(), floatIndex, value);
    }

    /**
     * Liefert den Chunk, in dem eine Entity liegt (O(1) über die Entity-Location-Tabelle, {@code #3438}).
     *
     * @param handle Handle
     * @return Chunk
     * @throws IllegalArgumentException wenn das Handle nicht lebt
     */
    public ArchetypeChunk chunkOf(long handle) {
        Archetype archetype = requireArchetype(handle);
        return archetype.chunkOfSlot(slotOf[EntityHandle.index(handle)]);
    }

    /**
     * Liefert die Chunk-Zeile einer Entity (O(1) über die Entity-Location-Tabelle, {@code #3438}).
     *
     * @param handle Handle
     * @return Zeile im Chunk {@link #chunkOf(long)}
     * @throws IllegalArgumentException wenn das Handle nicht lebt
     */
    public int rowOf(long handle) {
        Archetype archetype = requireArchetype(handle);
        return slotOf[EntityHandle.index(handle)] % archetype.chunkCapacity();
    }

    /**
     * Ruft {@code action} für jeden nicht-leeren Chunk aller Archetypes auf, die {@code requiredMask} enthalten.
     * Die Iteration erzeugt keine Heap-Objekte.
     *
     * @param requiredMask benötigte Komponenten-Bits
     * @param action       Chunk-Verarbeitung
     */
    public void forEachChunk(long requiredMask, Consumer<ArchetypeChunk> action) {
        for (int a = 0; a < archetypes.size(); a++) {
            Archetype archetype = archetypes.get(a);
            if ((archetype.mask() & requiredMask) != requiredMask) {
                continue;
            }
            for (int c = 0; c < archetype.chunkCount(); c++) {
                action.accept(archetype.chunk(c));
            }
        }
    }

    /**
     * Parallele Variante von {@link #forEachChunk(long, Consumer)}: verteilt Chunk-Bereiche zu je
     * {@link #PARALLEL_CHUNK_BATCH} Chunks als Kind-Jobs auf das {@link JobSystem} und kehrt erst zurück, wenn alle
     * fertig sind. Heap-Allokationen entstehen nur für die Job-Verwaltung (O(Chunks / Batch)), nicht pro Entity.
     * {@code action} muss für verschiedene Chunks parallel aufrufbar sein.
     *
     * @param requiredMask benötigte Komponenten-Bits
     * @param action       Chunk-Verarbeitung
     * @param jobs         Job-System
     * @throws java.util.concurrent.CompletionException wenn {@code action} fehlschlägt
     */
    public void forEachChunkParallel(long requiredMask, Consumer<ArchetypeChunk> action, JobSystem jobs) {
        JobSystem.JobHandle root = jobs.submit(() -> {
            for (int a = 0; a < archetypes.size(); a++) {
                Archetype archetype = archetypes.get(a);
                if ((archetype.mask() & requiredMask) != requiredMask) {
                    continue;
                }
                int count = archetype.chunkCount();
                for (int from = 0; from < count; from += PARALLEL_CHUNK_BATCH) {
                    int start = from;
                    int end = Math.min(count, from + PARALLEL_CHUNK_BATCH);
                    jobs.spawnChild(() -> {
                        for (int c = start; c < end; c++) {
                            action.accept(archetype.chunk(c));
                        }
                    });
                }
            }
        });
        jobs.waitFor(root);
    }

    /**
     * Kompiliert eine Query und abonniert sie für alle bestehenden und künftigen Archetypes ({@code #3430}).
     * Jeder Archetype wird genau einmal gegen den Deskriptor geprüft: beim Kompilieren (bestehende) bzw. bei seiner
     * Erstentstehung (neue).
     *
     * @param descriptor Query-Deskriptor
     * @return kompilierte Query
     */
    public EcsQuery query(QueryDescriptor descriptor) {
        EcsQuery query = new EcsQuery(this, descriptor);
        for (int a = 0; a < archetypes.size(); a++) {
            query.offer(archetypes.get(a));
        }
        queries.add(query);
        return query;
    }

    /**
     * Liefert (oder erzeugt) einen Sparse-Set-Tag-Speicher ({@code #3428}). Tags ändern weder Archetype noch
     * Chunk-Inhalt; beim {@link #despawn(long)} wird die Entity aus allen Tag-Speichern entfernt.
     *
     * @param name Tag-Name
     * @return Tag-Speicher mit Kapazität der Entity-Registry
     */
    public SparseTagStorage sparseTag(String name) {
        return sparseTags.computeIfAbsent(name, n -> new SparseTagStorage(n, registry.capacity()));
    }

    /**
     * Liefert die Singleton-Ressourcen der Welt ({@code #3436}).
     *
     * @return Ressourcen-Registry
     */
    public ResourceRegistry resources() {
        return resources;
    }

    /**
     * Liefert den aktuellen globalen Change-Tick, mit dem Schreibzugriffe Spalten stempeln ({@code #3431}).
     *
     * @return Change-Tick (monoton, startet bei 1)
     */
    public long changeTick() {
        return changeTick;
    }

    /**
     * Erhöht den globalen Change-Tick; nachfolgende Schreibzugriffe erhalten einen größeren Stempel.
     *
     * @return neuer Change-Tick
     */
    public long advanceChangeTick() {
        return ++changeTick;
    }

    /**
     * Liefert alle Archetypes in Erzeugungsreihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<Archetype> archetypes() {
        return Collections.unmodifiableList(archetypes);
    }

    /**
     * Liefert die Anzahl lebendiger Entities.
     *
     * @return Anzahl
     */
    public int entityCount() {
        return registry.aliveCount();
    }

    /**
     * Liefert die Entity-Registry.
     *
     * @return Registry
     */
    public EntityRegistry registry() {
        return registry;
    }

    /**
     * Liefert den Off-Heap-Chunk-Pool.
     *
     * @return Pool
     */
    public OffHeapBlockPool chunkPool() {
        return pool;
    }

    /**
     * Liefert alle lebendigen Entities in deterministischer Reihenfolge (aufsteigender Slot-Index).
     *
     * @return Handles
     */
    public long[] aliveEntities() {
        long[] result = new long[registry.aliveCount()];
        int n = 0;
        for (int index = 0; index < registry.highWater(); index++) {
            Archetype archetype = archetypeOf[index];
            if (archetype != null) {
                int slot = slotOf[index];
                result[n++] = archetype.chunkOfSlot(slot).entity(slot % archetype.chunkCapacity());
            }
        }
        return result;
    }

    /**
     * Instanziiert ein Prefab ({@code #3442}); Kurzform für {@link Prefab#instantiate(EcsWorld)}.
     *
     * @param prefab Prefab
     * @return neue Handles in Prefab-Reihenfolge
     */
    public long[] instantiate(Prefab prefab) {
        return prefab.instantiate(this);
    }

    /**
     * Gibt alle Chunks an den Pool zurück und schließt ihn.
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        for (Archetype archetype : archetypes) {
            archetype.releaseAll();
        }
        pool.close();
    }

    Archetype archetype(long mask) {
        archetypeLookups++;
        Archetype archetype = archetypesByMask.get(mask);
        if (archetype != null) {
            return archetype;
        }
        List<ComponentType> types = new ArrayList<>();
        for (int id = 0; id < ComponentType.MAX_COMPONENT_TYPES; id++) {
            if ((mask & (1L << id)) != 0) {
                if (componentsById[id] == null) {
                    throw new IllegalArgumentException("unknown component bit " + id);
                }
                types.add(componentsById[id]);
            }
        }
        archetype = new Archetype(mask, types, this);
        archetypesByMask.put(mask, archetype);
        archetypes.add(archetype);
        for (int q = 0; q < queries.size(); q++) {
            queries.get(q).offer(archetype);
        }
        return archetype;
    }

    /**
     * Erzeugt eine Entity in {@code archetype}, ohne ihre Komponentenspalten zu nullen (Prefab-Klonen,
     * {@code #3442}); der Aufrufer beschreibt jede Spalte selbst.
     *
     * @param archetype Ziel-Archetype dieser Welt
     * @return Handle
     */
    long spawnUninitialized(Archetype archetype) {
        long handle = registry.spawn();
        int index = EntityHandle.index(handle);
        archetypeOf[index] = archetype;
        slotOf[index] = archetype.appendUninitialized(handle);
        return handle;
    }

    /**
     * Liefert die globale Zeile eines Handles ohne Lebendigkeitsprüfung (nur für frisch erzeugte Entities).
     *
     * @param handle lebendes Handle
     * @return globale Zeile ({@code chunkIndex * chunkCapacity + row})
     */
    int slotUnchecked(long handle) {
        return slotOf[EntityHandle.index(handle)];
    }

    /**
     * Prüft, ob die Location-Tabelle ein lebendes Handle auf {@code archetype}/{@code slot} abbildet.
     *
     * @param handle    Handle
     * @param archetype erwarteter Archetype
     * @param slot      erwartete globale Zeile
     * @return {@code true}, wenn lebendig und korrekt verortet
     */
    boolean locatedAt(long handle, Archetype archetype, int slot) {
        if (!registry.isAlive(handle)) {
            return false;
        }
        int index = EntityHandle.index(handle);
        return archetypeOf[index] == archetype && slotOf[index] == slot;
    }

    private Archetype requireArchetype(long handle) {
        if (!registry.isAlive(handle)) {
            throw new IllegalArgumentException("entity not alive: " + EntityHandle.format(handle));
        }
        return archetypeOf[EntityHandle.index(handle)];
    }

    private void detach(int index) {
        Archetype archetype = archetypeOf[index];
        int slot = slotOf[index];
        long moved = archetype.removeSwapBack(slot);
        if (moved != EntityHandle.NULL) {
            slotOf[EntityHandle.index(moved)] = slot;
        }
    }

    private void move(long handle, Archetype from, Archetype to) {
        int index = EntityHandle.index(handle);
        int oldSlot = slotOf[index];
        int newSlot = to.appendUninitialized(handle);
        ArchetypeChunk source = from.chunkOfSlot(oldSlot);
        int sourceRow = oldSlot % from.chunkCapacity();
        ArchetypeChunk target = to.chunkOfSlot(newSlot);
        int targetRow = newSlot % to.chunkCapacity();
        ComponentType[] targetTypes = to.typeArray();
        for (int t = 0; t < targetTypes.length; t++) {
            ComponentType type = targetTypes[t];
            if (from.contains(type)) {
                source.copyComponent(type, sourceRow, target, targetRow);
            } else {
                target.clearComponent(type, targetRow);
            }
        }
        detach(index);
        archetypeOf[index] = to;
        slotOf[index] = newSlot;
    }
}
