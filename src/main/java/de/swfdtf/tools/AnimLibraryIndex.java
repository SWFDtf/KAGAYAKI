package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Such- und Filter-Index für große Animationsbibliotheken ({@code #4970}).
 *
 * <p>Indexiert Clips nach Tags, Dauer, Root-Motion-Distanz und Schleifenfähigkeit und unterstützt kombinierte
 * Filterabfragen über Tausende von Einträgen.</p>
 */
public final class AnimLibraryIndex {

    /**
     * Indexierter Metadateneintrag eines Animationsclips.
     *
     * @param id eindeutige Clip-ID
     * @param tags zugeordnete Tags (unveränderlich)
     * @param durationSeconds Dauer in Sekunden (&ge; 0)
     * @param rootMotionDistance horizontale Root-Motion-Gesamtdistanz in Metern (&ge; 0)
     * @param looping {@code true}, wenn der Clip schleifenfähig ist
     */
    public record ClipEntry(String id, Set<String> tags, float durationSeconds,
                            float rootMotionDistance, boolean looping) {
        /**
         * Validiert Felder und kopiert Tags unveränderlich.
         *
         * @param id Clip-ID
         * @param tags Tags
         * @param durationSeconds Dauer
         * @param rootMotionDistance Root-Motion-Distanz
         * @param looping Schleifenfähigkeit
         */
        public ClipEntry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(tags, "tags");
            if (id.isBlank() || !(durationSeconds >= 0f) || !(rootMotionDistance >= 0f)) {
                throw new IllegalArgumentException("Ungültiger ClipEntry");
            }
            tags = Set.copyOf(tags);
        }
    }

    /**
     * Kombinierbare Filterabfrage (optionale Felder dürfen {@code null} sein).
     *
     * @param requiredTags Tags, die alle vorhanden sein müssen (leer = keine Einschränkung)
     * @param minDuration minimale Dauer in Sekunden
     * @param maxDuration maximale Dauer in Sekunden
     * @param minRootMotion minimale Root-Motion-Distanz in Metern
     * @param maxRootMotion maximale Root-Motion-Distanz in Metern
     * @param looping gewünschte Schleifenfähigkeit ({@code null} = egal)
     */
    public record Query(Set<String> requiredTags, Float minDuration, Float maxDuration,
                        Float minRootMotion, Float maxRootMotion, Boolean looping) {
        /**
         * Kopiert Tags unveränderlich.
         *
         * @param requiredTags benötigte Tags
         * @param minDuration minimale Dauer
         * @param maxDuration maximale Dauer
         * @param minRootMotion minimale Root-Motion-Distanz
         * @param maxRootMotion maximale Root-Motion-Distanz
         * @param looping Schleifenflag
         */
        public Query {
            requiredTags = requiredTags == null ? Set.of() : Set.copyOf(requiredTags);
        }
    }

    private final Map<String, ClipEntry> entries = new LinkedHashMap<>();

    /**
     * Erzeugt einen leeren Bibliotheks-Index.
     */
    public AnimLibraryIndex() {
    }

    /**
     * Fügt einen Eintrag hinzu oder aktualisiert ihn anhand seiner ID.
     *
     * @param entry Clip-Eintrag
     * @return {@code this}
     */
    public AnimLibraryIndex add(ClipEntry entry) {
        Objects.requireNonNull(entry, "entry");
        entries.put(entry.id(), entry);
        return this;
    }

    /**
     * Liefert die Anzahl der indexierten Clips.
     *
     * @return Anzahl
     */
    public int size() {
        return entries.size();
    }

    /**
     * Führt eine Filterabfrage aus und liefert alle passenden Einträge sortiert nach ID.
     *
     * @param query Filterkriterien
     * @return sortierte Trefferliste
     */
    public List<ClipEntry> search(Query query) {
        Objects.requireNonNull(query, "query");
        List<ClipEntry> matches = new ArrayList<>();
        for (ClipEntry entry : entries.values()) {
            if (matches(entry, query)) {
                matches.add(entry);
            }
        }
        matches.sort(Comparator.comparing(ClipEntry::id));
        return Collections.unmodifiableList(matches);
    }

    private static boolean matches(ClipEntry entry, Query query) {
        if (!entry.tags().containsAll(query.requiredTags())) {
            return false;
        }
        if (query.looping() != null && entry.looping() != query.looping()) {
            return false;
        }
        if (query.minDuration() != null && entry.durationSeconds() < query.minDuration()) {
            return false;
        }
        if (query.maxDuration() != null && entry.durationSeconds() > query.maxDuration()) {
            return false;
        }
        if (query.minRootMotion() != null && entry.rootMotionDistance() < query.minRootMotion()) {
            return false;
        }
        if (query.maxRootMotion() != null && entry.rootMotionDistance() > query.maxRootMotion()) {
            return false;
        }
        return true;
    }
}
