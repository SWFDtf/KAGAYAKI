package de.swfdtf.ecs;

import java.util.Arrays;
import java.util.function.Consumer;

/**
 * Kompilierte Query mit inkrementell gepflegter Archetype-Liste ({@code #3430}) und {@code Changed<T>}-Filter über
 * Chunk-Versionsstempel ({@code #3431}). Erzeugung über {@link EcsWorld#query(QueryDescriptor)}.
 *
 * <p>Die Welt bietet jeden Archetype genau einmal an ({@link #offer(Archetype)}): beim Kompilieren die bestehenden,
 * danach jeden neuen bei seiner Erstentstehung. Nur dort wird die Maske ausgewertet
 * ({@link #matchEvaluations()}); die Frame-Iteration läuft ausschließlich über die gecachte Archetype-Liste ohne
 * jede Masken-Berechnung.</p>
 *
 * <p>{@link #forEachChangedChunk(Consumer)} prüft je Chunk nur die Versionsstempel der Changed-Spalten gegen den
 * Change-Tick des letzten Laufs — O(ChunkCount), ohne Zugriff auf die Entity-Spalte.</p>
 */
public final class EcsQuery {

    private final EcsWorld world;
    private final QueryDescriptor descriptor;
    private final ComponentType[] changedTypes;
    private Archetype[] matched = new Archetype[8];
    private int matchedCount;
    private long matchEvaluations;
    private long chunksTested;
    private long lastRunTick;

    EcsQuery(EcsWorld world, QueryDescriptor descriptor) {
        this.world = world;
        this.descriptor = descriptor;
        this.changedTypes = descriptor.changedTypesInternal();
    }

    void offer(Archetype archetype) {
        matchEvaluations++;
        if (descriptor.matches(archetype.mask())) {
            if (matchedCount == matched.length) {
                matched = Arrays.copyOf(matched, matchedCount * 2);
            }
            matched[matchedCount++] = archetype;
        }
    }

    /**
     * Liefert den Deskriptor.
     *
     * @return Deskriptor
     */
    public QueryDescriptor descriptor() {
        return descriptor;
    }

    /**
     * Liefert die Anzahl passender Archetypes.
     *
     * @return Anzahl
     */
    public int archetypeCount() {
        return matchedCount;
    }

    /**
     * Liefert einen passenden Archetype.
     *
     * @param index Index in {@code [0, archetypeCount())}
     * @return Archetype
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public Archetype archetype(int index) {
        if (index < 0 || index >= matchedCount) {
            throw new IndexOutOfBoundsException(index);
        }
        return matched[index];
    }

    /**
     * Liefert, wie oft insgesamt ein Archetype gegen den Deskriptor geprüft wurde (einmal je Archetype).
     *
     * @return Anzahl Masken-Auswertungen
     */
    public long matchEvaluations() {
        return matchEvaluations;
    }

    /**
     * Liefert die Gesamtzahl der in {@link #forEachChangedChunk(Consumer)} geprüften Chunks.
     *
     * @return Anzahl geprüfter Chunks
     */
    public long chunksTested() {
        return chunksTested;
    }

    /**
     * Liefert den Change-Tick, bis zu dem der letzte {@link #forEachChangedChunk(Consumer)}-Lauf Änderungen
     * gesehen hat.
     *
     * @return Change-Tick ({@code 0} vor dem ersten Lauf)
     */
    public long lastRunTick() {
        return lastRunTick;
    }

    /**
     * Ruft {@code action} für jeden Chunk aller passenden Archetypes auf (ohne Changed-Filter, ohne Masken-Prüfung,
     * allokationsfrei).
     *
     * @param action Chunk-Verarbeitung
     */
    public void forEachChunk(Consumer<ArchetypeChunk> action) {
        for (int a = 0; a < matchedCount; a++) {
            Archetype archetype = matched[a];
            for (int c = 0; c < archetype.chunkCount(); c++) {
                action.accept(archetype.chunk(c));
            }
        }
    }

    /**
     * Ruft {@code action} nur für Chunks auf, deren Changed-Spalten seit dem letzten Lauf geschrieben wurden
     * (bei leerem Changed-Filter: alle Chunks). Unveränderte Chunks werden allein über
     * {@link ArchetypeChunk#columnVersion(ComponentType)} übersprungen. Danach gilt der aktuelle Change-Tick als
     * gesehen und die Welt schaltet ihn weiter, sodass spätere Schreibzugriffe beim nächsten Lauf erkannt werden.
     *
     * @param action Chunk-Verarbeitung
     * @return Anzahl besuchter Chunks
     */
    public int forEachChangedChunk(Consumer<ArchetypeChunk> action) {
        long since = lastRunTick;
        int visited = 0;
        for (int a = 0; a < matchedCount; a++) {
            Archetype archetype = matched[a];
            int chunkCount = archetype.chunkCount();
            chunksTested += chunkCount;
            for (int c = 0; c < chunkCount; c++) {
                ArchetypeChunk chunk = archetype.chunk(c);
                if (changedSince(chunk, since)) {
                    visited++;
                    action.accept(chunk);
                }
            }
        }
        lastRunTick = world.changeTick();
        world.advanceChangeTick();
        return visited;
    }

    private boolean changedSince(ArchetypeChunk chunk, long since) {
        if (changedTypes.length == 0) {
            return true;
        }
        for (int t = 0; t < changedTypes.length; t++) {
            if (chunk.columnVersion(changedTypes[t]) > since) {
                return true;
            }
        }
        return false;
    }
}
