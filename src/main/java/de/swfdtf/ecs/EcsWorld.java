package de.swfdtf.ecs;

import de.swfdtf.core.JobSystem;
import de.swfdtf.core.OffHeapBlockPool;

import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
 * <p>P1-Welle 7: Add/Remove-Component folgen den gecachten, vorberechneten Kanten des Archetype-Graphen
 * ({@code #3429}); {@link #query(QueryDescriptor)} liefert inkrementell abonnierte Queries ({@code #3430}); jede
 * Spalte trägt einen Change-Tick-Stempel ({@code #3431}); {@link #sparseTag(String)} speichert flüchtige Tags ohne
 * Archetype-Wechsel ({@code #3428}); {@link #resources()} hält typsichere Singleton-Ressourcen ({@code #3436}).</p>
 *
 * <p>P1-Welle 8 &amp; P2: {@link #addPair(long, RelationType, long)} macht {@code (RelationType, TargetEntity)}-Paare
 * zum Archetype-Bestandteil ({@code #3450}); {@link #setSharedComponent} gruppiert Entities über unveränderliche
 * Shared-Components in gemeinsame Chunks ({@code #3455}); {@link #onAdd}/{@link #onRemove}/{@link #onSet} feuern
 * deterministische reaktive Observer auf Komponentenebene ({@code #3456}); {@link #toBinarySnapshot()}/
 * {@link #fromBinarySnapshot(byte[])} serialisieren und laden Welten binär per Zstd ({@code #3452}). Welten mit
 * eigenem ID-Raum ({@link #EcsWorld(int, int)}) stempeln ihre Handles mit der ID-Raum-Nummer und lehnen fremde
 * Handles ab ({@code #3451}).</p>
 */
public final class EcsWorld implements AutoCloseable {

    /** Anzahl Chunks pro Job bei {@link #forEachChunkParallel(long, Consumer, JobSystem)}. */
    public static final int PARALLEL_CHUNK_BATCH = 32;

    /** Größte ID-Raum-Nummer einer isolierten Welt ({@code #3451}; Bit 7 ist {@link EntityHandle#FLAG_DEFERRED}). */
    public static final int MAX_ID_SPACE = 0x7F;

    private static final int SLAB_BLOCKS = 64;
    private static final long[] NO_PAIRS = new long[0];
    private static final SharedComponentType<?>[] NO_SHARED_TYPES = new SharedComponentType<?>[0];
    private static final Object[] NO_SHARED_VALUES = new Object[0];

    private final EntityRegistry registry;
    private final OffHeapBlockPool pool;
    private final Map<String, ComponentType> componentsByName = new LinkedHashMap<>();
    private final ComponentType[] componentsById = new ComponentType[ComponentType.MAX_COMPONENT_TYPES];
    private final Map<String, SharedComponentType<?>> sharedByName = new LinkedHashMap<>();
    private final List<SharedComponentType<?>> sharedById = new ArrayList<>();
    private final Map<Long, Archetype> archetypesByMask = new HashMap<>();
    private final Map<ComplexKey, Archetype> archetypesByComplex = new HashMap<>();
    private final Map<Long, List<Archetype>> archetypesByPair = new HashMap<>();
    private final Map<SharedEntry, List<Archetype>> archetypesByShared = new HashMap<>();
    private final Map<String, RelationType> relationsByName = new LinkedHashMap<>();
    private final int idSpace;
    private final List<Archetype> archetypes = new ArrayList<>();
    private Archetype[] archetypeArray = new Archetype[16];
    private int archetypeCount;
    private final Archetype[] archetypeOf;
    private final int[] slotOf;
    private final List<WeakReference<EcsQuery>> queries = new ArrayList<>();
    private final Map<String, SparseTagStorage> sparseTags = new LinkedHashMap<>();
    private final ResourceRegistry resources = new ResourceRegistry();
    @SuppressWarnings("unchecked")
    private final List<ComponentObserver>[] onAddObservers = new List[ComponentType.MAX_COMPONENT_TYPES];
    @SuppressWarnings("unchecked")
    private final List<ComponentObserver>[] onRemoveObservers = new List[ComponentType.MAX_COMPONENT_TYPES];
    @SuppressWarnings("unchecked")
    private final List<ComponentObserver>[] onSetObservers = new List[ComponentType.MAX_COMPONENT_TYPES];
    private long addObserverMask;
    private long removeObserverMask;
    private long setObserverMask;
    private Set<Long> despawningHandles;
    private long changeTick = 1L;
    private boolean closed;
    /** Anzahl Komponenten-Kopiervorgänge zwischen Chunk-Zeilen (Diagnose, {@code #3428}). */
    long componentCopies;
    /** Anzahl Archetype-Auflösungen über die Masken-Map (Diagnose, {@code #3429}). */
    long archetypeLookups;
    /** Anzahl bei Paar-Queries besuchter Archetypes (Diagnose, {@code #3450}). */
    long pairArchetypeVisits;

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
        this(maxEntities, 0);
    }

    /**
     * Erzeugt eine Welt mit eigenem ID-Raum ({@code #3451}): alle Handles tragen {@code idSpace} im Flag-Byte;
     * Handles anderer ID-Räume gelten in dieser Welt als nicht lebendig.
     *
     * @param maxEntities maximale Anzahl Entity-Slots
     * @param idSpace     ID-Raum-Nummer ({@code 0..}{@link #MAX_ID_SPACE}; {@code 0} = Standardwelt)
     * @throws IllegalArgumentException wenn {@code maxEntities < 1} oder {@code idSpace} außerhalb des Bereichs
     */
    public EcsWorld(int maxEntities, int idSpace) {
        if (idSpace < 0 || idSpace > MAX_ID_SPACE) {
            throw new IllegalArgumentException("idSpace out of range: " + idSpace);
        }
        this.idSpace = idSpace;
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
     * Registriert (oder liefert) einen Shared-Component-Typ ({@code #3455}).
     *
     * @param <T>       unveränderlicher Werttyp
     * @param name      eindeutiger Name
     * @param valueType Wertklasse (z. B. {@link MeshMaterialKey})
     * @return Shared-Component-Typ
     * @throws IllegalArgumentException bei Typkonflikt mit bestehender Registrierung
     */
    @SuppressWarnings("unchecked")
    public <T> SharedComponentType<T> sharedComponent(String name, Class<T> valueType) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(valueType, "valueType must not be null");
        SharedComponentType<?> existing = sharedByName.get(name);
        if (existing != null) {
            if (existing.valueType() != valueType) {
                throw new IllegalArgumentException("shared component " + name + " already registered with type "
                        + existing.valueType().getName());
            }
            return (SharedComponentType<T>) existing;
        }
        SharedComponentType<T> type = new SharedComponentType<>(sharedById.size(), name, valueType);
        sharedByName.put(name, type);
        sharedById.add(type);
        return type;
    }

    /**
     * Sucht einen registrierten Shared-Component-Typ per Name ({@code #3455}).
     *
     * @param name Name
     * @return Typ oder {@code null}
     */
    public SharedComponentType<?> sharedComponentType(String name) {
        return sharedByName.get(name);
    }

    /**
     * Sucht einen registrierten Shared-Component-Typ per ID ({@code #3455}).
     *
     * @param id Typ-ID
     * @return Typ
     * @throws IllegalArgumentException bei unbekannter ID
     */
    public SharedComponentType<?> sharedComponentType(int id) {
        if (id < 0 || id >= sharedById.size()) {
            throw new IllegalArgumentException("unknown shared component id " + id);
        }
        return sharedById.get(id);
    }

    /**
     * Setzt (oder ersetzt) eine unveränderliche Shared-Component einer Entity und verschiebt sie in den
     * entsprechenden Archetype-/Chunk-Batch ({@code #3455}).
     *
     * @param <T>    Werttyp
     * @param handle lebendes Handle
     * @param type   Shared-Component-Typ
     * @param value  unveränderlicher Wert (nicht {@code null})
     * @return {@code true}, wenn sich der Wert geändert hat (oder neu gesetzt wurde)
     * @throws IllegalArgumentException wenn das Handle nicht lebt oder der Wert nicht zum Typ passt
     */
    public <T> boolean setSharedComponent(long handle, SharedComponentType<T> type, T value) {
        Objects.requireNonNull(type, "type must not be null");
        T typed = type.cast(value);
        Archetype current = requireArchetype(handle);
        SharedComponentType<?>[] types = current.sharedTypeArray();
        Object[] values = current.sharedValueArray();
        int pos = findSharedIndex(types, type.id());
        if (pos >= 0) {
            if (values[pos].equals(typed)) {
                return false;
            }
            Object[] nextValues = values.clone();
            nextValues[pos] = typed;
            move(handle, current, archetype(current.mask(), current.pairArray(), types, nextValues));
            return true;
        }
        int insert = -pos - 1;
        SharedComponentType<?>[] nextTypes = new SharedComponentType<?>[types.length + 1];
        Object[] nextValues = new Object[values.length + 1];
        System.arraycopy(types, 0, nextTypes, 0, insert);
        System.arraycopy(values, 0, nextValues, 0, insert);
        nextTypes[insert] = type;
        nextValues[insert] = typed;
        System.arraycopy(types, insert, nextTypes, insert + 1, types.length - insert);
        System.arraycopy(values, insert, nextValues, insert + 1, values.length - insert);
        move(handle, current, archetype(current.mask(), current.pairArray(), nextTypes, nextValues));
        return true;
    }

    /**
     * Entfernt eine Shared-Component von einer Entity ({@code #3455}).
     *
     * @param handle lebendes Handle
     * @param type   Shared-Component-Typ
     * @return {@code true}, wenn die Shared-Component vorhanden war
     * @throws IllegalArgumentException wenn das Handle nicht lebt
     */
    public boolean removeSharedComponent(long handle, SharedComponentType<?> type) {
        Objects.requireNonNull(type, "type must not be null");
        Archetype current = requireArchetype(handle);
        SharedComponentType<?>[] types = current.sharedTypeArray();
        int pos = findSharedIndex(types, type.id());
        if (pos < 0) {
            return false;
        }
        Object[] values = current.sharedValueArray();
        SharedComponentType<?>[] nextTypes = new SharedComponentType<?>[types.length - 1];
        Object[] nextValues = new Object[values.length - 1];
        System.arraycopy(types, 0, nextTypes, 0, pos);
        System.arraycopy(values, 0, nextValues, 0, pos);
        System.arraycopy(types, pos + 1, nextTypes, pos, nextTypes.length - pos);
        System.arraycopy(values, pos + 1, nextValues, pos, nextValues.length - pos);
        move(handle, current, archetype(current.mask(), current.pairArray(), nextTypes, nextValues));
        return true;
    }

    /**
     * Liefert den aktuellen Shared-Component-Wert einer Entity ({@code #3455}).
     *
     * @param <T>    Werttyp
     * @param handle Handle
     * @param type   Shared-Component-Typ
     * @return Wert oder {@code null}, wenn tot oder nicht gesetzt
     */
    public <T> T getSharedComponent(long handle, SharedComponentType<T> type) {
        if (!isAlive(handle)) {
            return null;
        }
        return archetypeOf[EntityHandle.index(handle)].sharedComponent(type);
    }

    /**
     * Erzeugt eine Entity direkt im Archetype mit einer Shared-Component ({@code #3455}).
     *
     * @param <T>         Werttyp
     * @param sharedType  Shared-Component-Typ
     * @param sharedValue unveränderlicher Wert
     * @param types       Komponententypen
     * @return Handle
     */
    public <T> long spawnShared(SharedComponentType<T> sharedType, T sharedValue, ComponentType... types) {
        Objects.requireNonNull(sharedType, "sharedType must not be null");
        T typed = sharedType.cast(sharedValue);
        long mask = ComponentType.maskOf(types);
        Archetype archetype = archetype(mask, NO_PAIRS,
                new SharedComponentType<?>[] {sharedType}, new Object[] {typed});
        return spawnInArchetype(archetype);
    }

    /**
     * Liefert alle Archetypes mit der angegebenen Shared-Component-Ausprägung in O(1) über den Shared-Index
     * ({@code #3455}).
     *
     * @param <T>   Werttyp
     * @param type  Shared-Component-Typ
     * @param value gesuchter Wert
     * @return unveränderliche Liste passender Archetypes
     */
    public <T> List<Archetype> sharedArchetypes(SharedComponentType<T> type, T value) {
        Objects.requireNonNull(type, "type must not be null");
        T typed = type.cast(value);
        List<Archetype> matching = archetypesByShared.get(new SharedEntry(type.id(), typed));
        return matching == null ? List.of() : Collections.unmodifiableList(matching);
    }

    /**
     * Iteriert über alle nicht-leeren Chunks, die {@code requiredMask} und die Shared-Component {@code (type, value)}
     * tragen ({@code #3455}).
     *
     * @param <T>          Werttyp
     * @param requiredMask benötigte Komponenten-Maske
     * @param type         Shared-Component-Typ
     * @param value        gesuchter Wert
     * @param action       Chunk-Verarbeitung
     */
    public <T> void forEachSharedChunk(long requiredMask, SharedComponentType<T> type, T value,
                                       Consumer<ArchetypeChunk> action) {
        Objects.requireNonNull(type, "type must not be null");
        T typed = type.cast(value);
        List<Archetype> matching = archetypesByShared.get(new SharedEntry(type.id(), typed));
        if (matching == null) {
            return;
        }
        for (int a = 0; a < matching.size(); a++) {
            Archetype archetype = matching.get(a);
            if ((archetype.mask() & requiredMask) != requiredMask) {
                continue;
            }
            ArchetypeChunk[] arr = archetype.chunkArray();
            int count = archetype.chunkCount();
            for (int c = 0; c < count; c++) {
                action.accept(arr[c]);
            }
        }
    }

    /**
     * Registriert einen reaktiven Observer für ein Komponenten-Ereignis ({@code #3456}). Observer desselben Typs
     * und Ereignisses feuern deterministisch in Registrierungsreihenfolge.
     *
     * @param event    Ereignisart ({@link ObserverEvent#ON_ADD}, {@link ObserverEvent#ON_REMOVE},
     *                 {@link ObserverEvent#ON_SET})
     * @param type     Komponententyp
     * @param observer Callback
     * @return Abmelde-Handle
     */
    public ObserverHandle observe(ObserverEvent event, ComponentType type, ComponentObserver observer) {
        Objects.requireNonNull(event, "event must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(observer, "observer must not be null");
        int id = type.id();
        List<ComponentObserver>[] table = observerTable(event);
        List<ComponentObserver> list = table[id];
        if (list == null) {
            list = new ArrayList<>(2);
            table[id] = list;
        }
        list.add(observer);
        updateObserverMask(event, id, true);
        return new ObserverHandle(this, event, id, observer);
    }

    /**
     * Registriert einen {@link ObserverEvent#ON_ADD}-Observer ({@code #3456}).
     *
     * @param type     Komponententyp
     * @param observer Callback
     * @return Abmelde-Handle
     */
    public ObserverHandle onAdd(ComponentType type, ComponentObserver observer) {
        return observe(ObserverEvent.ON_ADD, type, observer);
    }

    /**
     * Registriert einen {@link ObserverEvent#ON_REMOVE}-Observer ({@code #3456}). Feuert deterministisch beim
     * {@link #removeComponent} und beim {@link #despawn} vor Freigabe der Komponentendaten.
     *
     * @param type     Komponententyp
     * @param observer Callback
     * @return Abmelde-Handle
     */
    public ObserverHandle onRemove(ComponentType type, ComponentObserver observer) {
        return observe(ObserverEvent.ON_REMOVE, type, observer);
    }

    /**
     * Registriert einen {@link ObserverEvent#ON_SET}-Observer ({@code #3456}).
     *
     * @param type     Komponententyp
     * @param observer Callback
     * @return Abmelde-Handle
     */
    public ObserverHandle onSet(ComponentType type, ComponentObserver observer) {
        return observe(ObserverEvent.ON_SET, type, observer);
    }

    /**
     * Benachrichtigt registrierte {@link ObserverEvent#ON_SET}-Observer explizit nach direkten Speicherzugriffen
     * ({@code #3456}).
     *
     * @param handle lebendes Handle
     * @param type   Komponententyp
     * @throws IllegalArgumentException wenn das Handle nicht lebt oder die Komponente nicht besitzt
     */
    public void notifySet(long handle, ComponentType type) {
        Archetype archetype = requireArchetype(handle);
        if (!archetype.contains(type)) {
            throw new IllegalArgumentException("entity does not have component " + type.name());
        }
        int slot = slotOf[EntityHandle.index(handle)];
        ArchetypeChunk chunk = archetype.chunkOfSlot(slot);
        int row = Archetype.slotRow(slot);
        chunk.markChanged(type);
        fireOnSetIfObserved(type, chunk, row);
    }

    /**
     * Liefert die ID-Raum-Nummer dieser Welt ({@code #3451}).
     *
     * @return ID-Raum ({@code 0} = Standardwelt)
     */
    public int idSpace() {
        return idSpace;
    }

    /**
     * Registriert (oder liefert) einen Relationstyp ({@code #3450}); IDs werden ab 1 in Registrierungsreihenfolge
     * vergeben.
     *
     * @param name eindeutiger Name (z. B. {@code ChildOf})
     * @return Relationstyp
     * @throws IllegalArgumentException bei mehr als {@link RelationType#MAX_RELATION_TYPES} Relationstypen
     */
    public RelationType relation(String name) {
        RelationType existing = relationsByName.get(name);
        if (existing != null) {
            return existing;
        }
        RelationType relation = new RelationType(relationsByName.size() + 1, name);
        relationsByName.put(name, relation);
        return relation;
    }

    /**
     * Fügt das Paar {@code (relation, target)} hinzu und verschiebt die Entity in den Archetype mit diesem Paar
     * ({@code #3450}).
     *
     * @param handle   Entity
     * @param relation Relationstyp dieser Welt
     * @param target   lebendes Ziel dieser Welt
     * @return {@code true}, wenn das Paar neu ist
     * @throws IllegalArgumentException wenn Entity oder Ziel nicht leben
     */
    public boolean addPair(long handle, RelationType relation, long target) {
        Archetype current = requireArchetype(handle);
        requireArchetype(target);
        long pair = relation.pair(target);
        long[] pairs = current.pairArray();
        int at = Arrays.binarySearch(pairs, pair);
        if (at >= 0) {
            return false;
        }
        int insert = -at - 1;
        long[] next = new long[pairs.length + 1];
        System.arraycopy(pairs, 0, next, 0, insert);
        next[insert] = pair;
        System.arraycopy(pairs, insert, next, insert + 1, pairs.length - insert);
        move(handle, current, archetype(current.mask(), next, current.sharedTypeArray(), current.sharedValueArray()));
        return true;
    }

    /**
     * Entfernt das Paar {@code (relation, target)} ({@code #3450}).
     *
     * @param handle   Entity
     * @param relation Relationstyp
     * @param target   Ziel (darf bereits zerstört sein)
     * @return {@code true}, wenn das Paar vorhanden war
     * @throws IllegalArgumentException wenn die Entity nicht lebt
     */
    public boolean removePair(long handle, RelationType relation, long target) {
        Archetype current = requireArchetype(handle);
        long[] pairs = current.pairArray();
        int at = Arrays.binarySearch(pairs, relation.pair(target));
        if (at < 0) {
            return false;
        }
        long[] next = new long[pairs.length - 1];
        System.arraycopy(pairs, 0, next, 0, at);
        System.arraycopy(pairs, at + 1, next, at, next.length - at);
        move(handle, current, archetype(current.mask(), next, current.sharedTypeArray(), current.sharedValueArray()));
        return true;
    }

    /**
     * Prüft, ob eine Entity das Paar {@code (relation, target)} besitzt ({@code #3450}).
     *
     * @param handle   Entity
     * @param relation Relationstyp
     * @param target   Ziel
     * @return {@code true}, wenn lebendig und Paar vorhanden
     */
    public boolean hasPair(long handle, RelationType relation, long target) {
        return isAlive(handle) && archetypeOf[EntityHandle.index(handle)].hasPair(relation.pair(target));
    }

    /**
     * Liefert genau die Archetypes, die das Paar {@code (relation, target)} enthalten ({@code #3450}): ein
     * Hash-Zugriff auf den Paar-Index, keine Prüfung anderer Archetypes.
     *
     * @param relation Relationstyp
     * @param target   Ziel
     * @return unveränderliche Sicht (leer, wenn kein Archetype das Paar trägt)
     */
    public List<Archetype> pairArchetypes(RelationType relation, long target) {
        List<Archetype> matching = archetypesByPair.get(relation.pair(target));
        return matching == null ? List.of() : Collections.unmodifiableList(matching);
    }

    /**
     * Query nach {@code (relation, target)}: ruft {@code action} für jeden nicht-leeren Chunk der passenden
     * Archetypes auf ({@code #3450}). Kosten O(MatchingArchetypes + Chunks); andere Archetypes werden nicht besucht.
     *
     * @param relation Relationstyp
     * @param target   Ziel (z. B. Eltern-Entity bei {@code ChildOf})
     * @param action   Chunk-Verarbeitung
     */
    public void forEachPairChunk(RelationType relation, long target, Consumer<ArchetypeChunk> action) {
        List<Archetype> matching = archetypesByPair.get(relation.pair(target));
        if (matching == null) {
            return;
        }
        for (int a = 0; a < matching.size(); a++) {
            Archetype archetype = matching.get(a);
            pairArchetypeVisits++;
            ArchetypeChunk[] arr = archetype.chunkArray();
            int count = archetype.chunkCount();
            for (int c = 0; c < count; c++) {
                action.accept(arr[c]);
            }
        }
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
        return spawnInArchetype(archetype(mask));
    }

    private long spawnInArchetype(Archetype archetype) {
        long handle = registry.spawn(idSpace);
        int index = EntityHandle.index(handle);
        int slot = archetype.append(handle);
        archetypeOf[index] = archetype;
        slotOf[index] = slot;
        if ((addObserverMask & archetype.mask()) != 0L) {
            fireOnAddForSpawned(archetype, handle, archetype.chunkOfSlot(slot), Archetype.slotRow(slot));
        }
        return handle;
    }

    /**
     * Zerstört eine Entity. Registrierte {@link ObserverEvent#ON_REMOVE}-Observer feuern deterministisch vor
     * Freigabe bzw. Swap-Remove der Komponentendaten ({@code #3456}).
     *
     * @param handle Handle
     * @return {@code true}, wenn die Entity lebte
     */
    public boolean despawn(long handle) {
        if (!isAlive(handle)) {
            return false;
        }
        int index = EntityHandle.index(handle);
        Archetype current = archetypeOf[index];
        if ((removeObserverMask & current.mask()) != 0L) {
            if (despawningHandles == null) {
                despawningHandles = new HashSet<>();
            }
            if (!despawningHandles.add(handle)) {
                return false;
            }
            try {
                ComponentType[] types = current.typeArray();
                for (int t = 0; t < types.length; t++) {
                    ComponentType type = types[t];
                    if ((removeObserverMask & type.bit()) != 0L) {
                        Archetype curArch = archetypeOf[index];
                        int curSlot = slotOf[index];
                        fireObservers(onRemoveObservers[type.id()], handle, type,
                                curArch.chunkOfSlot(curSlot), Archetype.slotRow(curSlot));
                    }
                }
            } finally {
                despawningHandles.remove(handle);
            }
        }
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
        return EntityHandle.flags(handle) == idSpace && registry.isAlive(handle);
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
        ArchetypeEdge edge = current.addEdgeInfo(type.id());
        if (edge == null) {
            Archetype target = archetype(current.mask() | type.bit(), current.pairArray(),
                    current.sharedTypeArray(), current.sharedValueArray());
            edge = current.linkAdd(type, target);
        }
        int index = EntityHandle.index(handle);
        int newSlot = moveWithEdge(handle, index, current, edge);
        if ((addObserverMask & type.bit()) != 0L) {
            Archetype target = edge.target;
            fireObservers(onAddObservers[type.id()], handle, type,
                    target.chunkOfSlot(newSlot), Archetype.slotRow(newSlot));
        }
        return true;
    }

    /**
     * Entfernt eine Komponente und verschiebt die Entity in den neuen Archetype. Ein registrierter
     * {@link ObserverEvent#ON_REMOVE}-Observer feuert deterministisch vor der Migration ({@code #3456}).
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
        int index = EntityHandle.index(handle);
        if ((removeObserverMask & type.bit()) != 0L) {
            int curSlot = slotOf[index];
            fireObservers(onRemoveObservers[type.id()], handle, type,
                    current.chunkOfSlot(curSlot), Archetype.slotRow(curSlot));
            current = archetypeOf[index];
        }
        ArchetypeEdge edge = current.removeEdgeInfo(type.id());
        if (edge == null) {
            Archetype target = archetype(current.mask() & ~type.bit(), current.pairArray(),
                    current.sharedTypeArray(), current.sharedValueArray());
            target.linkAdd(type, current);
            edge = current.removeEdgeInfo(type.id());
        }
        moveWithEdge(handle, index, current, edge);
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
        return isAlive(handle) && archetypeOf[EntityHandle.index(handle)].contains(type);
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
        return archetype.chunkOfSlot(slot).getFloat(type, Archetype.slotRow(slot), floatIndex);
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
        archetype.chunkOfSlot(slot).setFloat(type, Archetype.slotRow(slot), floatIndex, value);
    }

    /**
     * Liest ein {@code int}-Feld einer Komponente.
     *
     * @param handle   Handle
     * @param type     Komponententyp
     * @param intIndex Int-Index innerhalb der Komponente
     * @return Wert
     */
    public int getInt(long handle, ComponentType type, int intIndex) {
        Archetype archetype = requireArchetype(handle);
        int slot = slotOf[EntityHandle.index(handle)];
        return archetype.chunkOfSlot(slot).getInt(type, Archetype.slotRow(slot), intIndex);
    }

    /**
     * Schreibt ein {@code int}-Feld einer Komponente.
     *
     * @param handle   Handle
     * @param type     Komponententyp
     * @param intIndex Int-Index innerhalb der Komponente
     * @param value    Wert
     */
    public void setInt(long handle, ComponentType type, int intIndex, int value) {
        Archetype archetype = requireArchetype(handle);
        int slot = slotOf[EntityHandle.index(handle)];
        archetype.chunkOfSlot(slot).setInt(type, Archetype.slotRow(slot), intIndex, value);
    }

    /**
     * Liest ein {@code long}-Feld einer Off-Heap-Komponente.
     *
     * @param handle    Handle
     * @param type      Komponententyp
     * @param longIndex Long-Index innerhalb der Komponente
     * @return Wert
     */
    public long getLong(long handle, ComponentType type, int longIndex) {
        Archetype archetype = requireArchetype(handle);
        int slot = slotOf[EntityHandle.index(handle)];
        return archetype.chunkOfSlot(slot).getLong(type, Archetype.slotRow(slot), longIndex);
    }

    /**
     * Schreibt ein {@code long}-Feld einer Off-Heap-Komponente.
     *
     * @param handle    Handle
     * @param type      Komponententyp
     * @param longIndex Long-Index innerhalb der Komponente
     * @param value     Wert
     */
    public void setLong(long handle, ComponentType type, int longIndex, long value) {
        Archetype archetype = requireArchetype(handle);
        int slot = slotOf[EntityHandle.index(handle)];
        archetype.chunkOfSlot(slot).setLong(type, Archetype.slotRow(slot), longIndex, value);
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
        requireArchetype(handle);
        return Archetype.slotRow(slotOf[EntityHandle.index(handle)]);
    }

    /**
     * Ruft {@code action} für jeden nicht-leeren Chunk aller Archetypes auf, die {@code requiredMask} enthalten.
     * Die Iteration erzeugt keine Heap-Objekte.
     *
     * @param requiredMask benötigte Komponenten-Bits
     * @param action       Chunk-Verarbeitung
     */
    public void forEachChunk(long requiredMask, Consumer<ArchetypeChunk> action) {
        Archetype[] arr = archetypeArray;
        int n = archetypeCount;
        for (int a = 0; a < n; a++) {
            Archetype archetype = arr[a];
            if ((archetype.mask() & requiredMask) != requiredMask) {
                continue;
            }
            ArchetypeChunk[] chunks = archetype.chunkArray();
            int chunkCount = archetype.chunkCount();
            for (int c = 0; c < chunkCount; c++) {
                action.accept(chunks[c]);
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
            Archetype[] arr = archetypeArray;
            int n = archetypeCount;
            for (int a = 0; a < n; a++) {
                Archetype archetype = arr[a];
                if ((archetype.mask() & requiredMask) != requiredMask) {
                    continue;
                }
                int count = archetype.chunkCount();
                ArchetypeChunk[] chunks = archetype.chunkArray();
                for (int from = 0; from < count; from += PARALLEL_CHUNK_BATCH) {
                    int start = from;
                    int end = Math.min(count, from + PARALLEL_CHUNK_BATCH);
                    jobs.spawnChild(() -> {
                        for (int c = start; c < end; c++) {
                            action.accept(chunks[c]);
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
        pruneDeadQueries();
        EcsQuery query = new EcsQuery(this, descriptor);
        for (int a = 0; a < archetypeCount; a++) {
            query.offer(archetypeArray[a]);
        }
        queries.add(new WeakReference<>(query));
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
                result[n++] = archetype.chunkOfSlot(slot).rawEntity(Archetype.slotRow(slot));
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
     * Serialisiert diese Welt verlustfrei als Zstd-komprimierten Binär-Snapshot inkl. XXH3-Prüfsumme ({@code #3452}).
     *
     * @return Binär-Snapshot
     */
    public byte[] toBinarySnapshot() {
        return WorldBinarySerializer.serialize(this);
    }

    /**
     * Lädt eine neue Welt aus einem Binär-Snapshot inkl. Prüfsummen-Verifikation ({@code #3452}).
     *
     * @param data Binär-Snapshot aus {@link #toBinarySnapshot()}
     * @return wiederhergestellte Welt
     * @throws IllegalArgumentException bei ungültigem Format oder Prüfsummenfehler
     */
    public static EcsWorld fromBinarySnapshot(byte[] data) {
        return WorldBinarySerializer.deserialize(data);
    }

    /**
     * Stellt den Zustand dieser Welt in-place aus einem Binär-Snapshot wieder her ({@code #3452}).
     *
     * @param data Binär-Snapshot
     * @throws IllegalArgumentException bei ungültigem Format, Prüfsummenfehler oder inkompatibler Kapazität
     */
    public void restoreFromBinarySnapshot(byte[] data) {
        WorldBinarySerializer.deserializeInto(data, this);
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
        for (int i = 0; i < archetypeCount; i++) {
            archetypeArray[i].releaseAll();
        }
        pool.close();
    }

    Archetype archetype(long mask) {
        return archetype(mask, NO_PAIRS, NO_SHARED_TYPES, NO_SHARED_VALUES);
    }

    Archetype archetype(long mask, long[] sortedPairs, SharedComponentType<?>[] sortedSharedTypes,
                        Object[] sortedSharedValues) {
        archetypeLookups++;
        boolean simple = sortedPairs.length == 0 && sortedSharedTypes.length == 0;
        ComplexKey complexKey = simple ? null
                : new ComplexKey(mask, sortedPairs, sortedSharedTypes, sortedSharedValues);
        Archetype archetype = simple ? archetypesByMask.get(mask) : archetypesByComplex.get(complexKey);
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
        archetype = new Archetype(mask, sortedPairs, sortedSharedTypes, sortedSharedValues, types, this);
        if (simple) {
            archetypesByMask.put(mask, archetype);
        } else {
            archetypesByComplex.put(complexKey, archetype);
            for (long pair : sortedPairs) {
                archetypesByPair.computeIfAbsent(pair, p -> new ArrayList<>()).add(archetype);
            }
            for (int i = 0; i < sortedSharedTypes.length; i++) {
                SharedEntry entry = new SharedEntry(sortedSharedTypes[i].id(), sortedSharedValues[i]);
                archetypesByShared.computeIfAbsent(entry, e -> new ArrayList<>()).add(archetype);
            }
        }
        archetypes.add(archetype);
        if (archetypeCount == archetypeArray.length) {
            archetypeArray = Arrays.copyOf(archetypeArray, archetypeCount * 2);
        }
        archetypeArray[archetypeCount++] = archetype;
        offerToQueries(archetype);
        return archetype;
    }

    List<ComponentType> registeredComponents() {
        return List.copyOf(componentsByName.values());
    }

    List<RelationType> registeredRelations() {
        return List.copyOf(relationsByName.values());
    }

    List<SharedComponentType<?>> registeredSharedComponents() {
        return List.copyOf(sharedById);
    }

    Map<String, SparseTagStorage> sparseTagMap() {
        return sparseTags;
    }

    void setChangeTickRaw(long tick) {
        this.changeTick = tick;
    }

    void clearChunksAndLocationsForRestore() {
        for (int i = 0; i < archetypeCount; i++) {
            archetypeArray[i].releaseAll();
        }
        int hw = registry.highWater();
        Arrays.fill(archetypeOf, 0, hw, null);
        Arrays.fill(slotOf, 0, hw, 0);
        for (SparseTagStorage tags : sparseTags.values()) {
            tags.clear();
        }
    }

    void indexRestoredEntity(long handle, Archetype archetype, int packedSlot) {
        int index = EntityHandle.index(handle);
        archetypeOf[index] = archetype;
        slotOf[index] = packedSlot;
    }

    void fireOnAddForSpawned(Archetype archetype, long handle, ArchetypeChunk chunk, int row) {
        if ((addObserverMask & archetype.mask()) == 0L) {
            return;
        }
        ComponentType[] types = archetype.typeArray();
        for (int t = 0; t < types.length; t++) {
            ComponentType type = types[t];
            if ((addObserverMask & type.bit()) != 0L) {
                fireObservers(onAddObservers[type.id()], handle, type, chunk, row);
            }
        }
    }

    void fireOnSetIfObserved(ComponentType type, ArchetypeChunk chunk, int row) {
        if ((setObserverMask & type.bit()) != 0L) {
            fireObservers(onSetObservers[type.id()], chunk.rawEntity(row), type, chunk, row);
        }
    }

    void unregisterObserver(ObserverEvent event, int componentId, ComponentObserver observer) {
        List<ComponentObserver>[] table = observerTable(event);
        List<ComponentObserver> list = table[componentId];
        if (list != null) {
            list.remove(observer);
            if (list.isEmpty()) {
                updateObserverMask(event, componentId, false);
            }
        }
    }

    int liveQueryCount() {
        pruneDeadQueries();
        return queries.size();
    }

    /**
     * Erzeugt eine Entity in {@code archetype}, ohne ihre Komponentenspalten zu nullen (Prefab-Klonen,
     * {@code #3442}); der Aufrufer beschreibt jede Spalte selbst.
     *
     * @param archetype Ziel-Archetype dieser Welt
     * @return Handle
     */
    long spawnUninitialized(Archetype archetype) {
        long handle = registry.spawn(idSpace);
        int index = EntityHandle.index(handle);
        archetypeOf[index] = archetype;
        slotOf[index] = archetype.appendUninitialized(handle);
        return handle;
    }

    /**
     * Liefert die gepackte Zeile eines Handles ohne Lebendigkeitsprüfung (nur für frisch erzeugte Entities).
     *
     * @param handle lebendes Handle
     * @return gepackte Zeile ({@code (chunkIndex << 16) | row})
     */
    int slotUnchecked(long handle) {
        return slotOf[EntityHandle.index(handle)];
    }

    /**
     * Prüft, ob die Location-Tabelle ein lebendes Handle auf {@code archetype}/{@code slot} abbildet.
     *
     * @param handle    Handle
     * @param archetype erwarteter Archetype
     * @param slot      erwartete gepackte Zeile
     * @return {@code true}, wenn lebendig und korrekt verortet
     */
    boolean locatedAt(long handle, Archetype archetype, int slot) {
        if (!registry.isAlive(handle)) {
            return false;
        }
        int index = EntityHandle.index(handle);
        return archetypeOf[index] == archetype && slotOf[index] == slot;
    }

    private void fireObservers(List<ComponentObserver> list, long handle, ComponentType type,
                               ArchetypeChunk chunk, int row) {
        if (list == null || list.isEmpty()) {
            return;
        }
        int n = list.size();
        if (n == 1) {
            list.get(0).onEvent(this, handle, type, chunk, row);
            return;
        }
        ComponentObserver[] snapshot = list.toArray(new ComponentObserver[0]);
        for (int i = 0; i < snapshot.length; i++) {
            snapshot[i].onEvent(this, handle, type, chunk, row);
        }
    }

    private List<ComponentObserver>[] observerTable(ObserverEvent event) {
        return switch (event) {
            case ON_ADD -> onAddObservers;
            case ON_REMOVE -> onRemoveObservers;
            case ON_SET -> onSetObservers;
        };
    }

    private void updateObserverMask(ObserverEvent event, int id, boolean enabled) {
        long bit = 1L << id;
        switch (event) {
            case ON_ADD -> addObserverMask = enabled ? (addObserverMask | bit) : (addObserverMask & ~bit);
            case ON_REMOVE -> removeObserverMask = enabled ? (removeObserverMask | bit) : (removeObserverMask & ~bit);
            case ON_SET -> setObserverMask = enabled ? (setObserverMask | bit) : (setObserverMask & ~bit);
        }
    }

    private void offerToQueries(Archetype archetype) {
        for (int q = queries.size() - 1; q >= 0; q--) {
            EcsQuery query = queries.get(q).get();
            if (query == null) {
                queries.remove(q);
            } else {
                query.offer(archetype);
            }
        }
    }

    private void pruneDeadQueries() {
        for (int q = queries.size() - 1; q >= 0; q--) {
            if (queries.get(q).get() == null) {
                queries.remove(q);
            }
        }
    }

    private Archetype requireArchetype(long handle) {
        if (!isAlive(handle)) {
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

    private int moveWithEdge(long handle, int index, Archetype from, ArchetypeEdge edge) {
        Archetype to = edge.target;
        int oldSlot = slotOf[index];
        int newSlot = to.appendUninitialized(handle);
        ArchetypeChunk source = from.chunkOfSlot(oldSlot);
        int sourceRow = oldSlot & Archetype.SLOT_ROW_MASK;
        ArchetypeChunk target = to.chunkOfSlot(newSlot);
        int targetRow = newSlot & Archetype.SLOT_ROW_MASK;
        long tick = changeTick;
        int copyCount = edge.copyCount;
        for (int i = 0; i < copyCount; i++) {
            int id = edge.copyTypeIds[i];
            target.setColumnVersion(id, tick);
            if (edge.copyFloat[i]) {
                int floats = edge.copySizes[i];
                float[] srcArr = source.floatColumnUnchecked(id);
                float[] dstArr = target.floatColumnUnchecked(id);
                int s = sourceRow * floats;
                int d = targetRow * floats;
                if (floats == 2) {
                    dstArr[d] = srcArr[s];
                    dstArr[d + 1] = srcArr[s + 1];
                } else if (floats == 3) {
                    dstArr[d] = srcArr[s];
                    dstArr[d + 1] = srcArr[s + 1];
                    dstArr[d + 2] = srcArr[s + 2];
                } else if (floats <= 16) {
                    for (int f = 0; f < floats; f++) {
                        dstArr[d + f] = srcArr[s + f];
                    }
                } else {
                    System.arraycopy(srcArr, s, dstArr, d, floats);
                }
            } else {
                int bytes = edge.copySizes[i];
                int s = edge.copySrcOffsets[i] + sourceRow * bytes;
                int d = edge.copyDstOffsets[i] + targetRow * bytes;
                ByteBuffer srcMem = source.memory();
                ByteBuffer dstMem = target.memory();
                if (bytes == Integer.BYTES) {
                    dstMem.putInt(d, srcMem.getInt(s));
                } else if (bytes == Long.BYTES) {
                    dstMem.putLong(d, srcMem.getLong(s));
                } else if (bytes <= 64 && (bytes & (Integer.BYTES - 1)) == 0) {
                    for (int b = 0; b < bytes; b += Integer.BYTES) {
                        dstMem.putInt(d + b, srcMem.getInt(s + b));
                    }
                } else {
                    dstMem.put(d, srcMem, s, bytes);
                }
            }
        }
        componentCopies += copyCount;
        if (edge.hasAdded) {
            int id = edge.addedTypeId;
            target.setColumnVersion(id, tick);
            if (edge.addedFloat) {
                int floats = edge.addedSize;
                float[] dstArr = target.floatColumnUnchecked(id);
                int d = targetRow * floats;
                for (int f = 0; f < floats; f++) {
                    dstArr[d + f] = 0.0f;
                }
            } else {
                int bytes = edge.addedSize;
                int d = edge.addedDstOffset + targetRow * bytes;
                ByteBuffer dstMem = target.memory();
                if (bytes == Integer.BYTES) {
                    dstMem.putInt(d, 0);
                } else if (bytes == Long.BYTES) {
                    dstMem.putLong(d, 0L);
                } else {
                    int b = 0;
                    for (; b + Integer.BYTES <= bytes; b += Integer.BYTES) {
                        dstMem.putInt(d + b, 0);
                    }
                    for (; b < bytes; b++) {
                        dstMem.put(d + b, (byte) 0);
                    }
                }
            }
        }
        long moved = from.removeSwapBack(oldSlot);
        if (moved != EntityHandle.NULL) {
            slotOf[EntityHandle.index(moved)] = oldSlot;
        }
        archetypeOf[index] = to;
        slotOf[index] = newSlot;
        return newSlot;
    }

    private void move(long handle, Archetype from, Archetype to) {
        int index = EntityHandle.index(handle);
        int oldSlot = slotOf[index];
        int newSlot = to.appendUninitialized(handle);
        ArchetypeChunk source = from.chunkOfSlot(oldSlot);
        int sourceRow = Archetype.slotRow(oldSlot);
        ArchetypeChunk target = to.chunkOfSlot(newSlot);
        int targetRow = Archetype.slotRow(newSlot);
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

    private static int findSharedIndex(SharedComponentType<?>[] types, int id) {
        int lo = 0;
        int hi = types.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int midId = types[mid].id();
            if (midId < id) {
                lo = mid + 1;
            } else if (midId > id) {
                hi = mid - 1;
            } else {
                return mid;
            }
        }
        return -(lo + 1);
    }

    /** Index-Schlüssel für eine einzelne Shared-Component-Ausprägung ({@code #3455}). */
    private record SharedEntry(int typeId, Object value) {
    }

    /** Archetype-Schlüssel aus Maske, Paaren und Shared-Components ({@code #3450}, {@code #3455}). */
    private static final class ComplexKey {
        private final long mask;
        private final long[] pairs;
        private final int[] sharedIds;
        private final Object[] sharedValues;
        private final int hash;

        private ComplexKey(long mask, long[] pairs, SharedComponentType<?>[] sharedTypes, Object[] sharedValues) {
            this.mask = mask;
            this.pairs = pairs;
            this.sharedIds = new int[sharedTypes.length];
            for (int i = 0; i < sharedTypes.length; i++) {
                this.sharedIds[i] = sharedTypes[i].id();
            }
            this.sharedValues = sharedValues;
            int h = Long.hashCode(mask);
            h = 31 * h + Arrays.hashCode(pairs);
            h = 31 * h + Arrays.hashCode(sharedIds);
            h = 31 * h + Arrays.hashCode(sharedValues);
            this.hash = h;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ComplexKey other && other.mask == mask
                    && Arrays.equals(other.pairs, pairs)
                    && Arrays.equals(other.sharedIds, sharedIds)
                    && Arrays.equals(other.sharedValues, sharedValues);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}
