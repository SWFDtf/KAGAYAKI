package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Relevanz- und Interest-Management ({@code #5051}): Ein gleichmäßiges räumliches Gitter bestimmt pro Client
 * (Betrachter mit Position, Radius und Sichtbarkeitsgruppen-Maske) die sichtbaren Entitäten. Unter einem
 * Bandbreitenbudget wählt eine Prioritätsakkumulation je (Client, Entität) die zu sendenden Entitäten: Der
 * Akkumulator wächst jeden Tick um {@code Priorität / (1 + Distanz / Zellgröße)}, gesendete Entitäten werden
 * zurückgesetzt, daher verhungert keine relevante Entität.
 */
public final class InterestGrid {

    /**
     * Zustand einer Entität im Gitter.
     *
     * @param id        Entitäts-ID
     * @param x         Position X
     * @param y         Position Y
     * @param groupMask Sichtbarkeitsgruppen (Bitmaske)
     * @param priority  Basispriorität
     * @param payload   Nutzdaten der Replikation
     */
    public record Entry(int id, float x, float y, int groupMask, float priority, byte[] payload) {
    }

    /**
     * Ergebnis einer Auswahl.
     *
     * @param entityIds gewählte Entitäten (absteigend nach Akkumulator)
     * @param bytes     serialisierte Größe der Aktualisierung
     */
    public record Selection(int[] entityIds, int bytes) {
    }

    private record Viewer(float x, float y, float radius, int groupMask) {
    }

    private final float cellSize;
    private final Map<Integer, Entry> entries = new HashMap<>();
    private final Map<Long, Set<Integer>> cells = new HashMap<>();
    private final Map<Integer, Viewer> viewers = new HashMap<>();
    private final Map<Integer, Map<Integer, Float>> accumulators = new HashMap<>();

    /**
     * Erzeugt ein Gitter.
     *
     * @param cellSize Kantenlänge einer Zelle in Weltraumeinheiten
     * @throws IllegalArgumentException bei nicht positiver Zellgröße
     */
    public InterestGrid(float cellSize) {
        if (!(cellSize > 0f)) {
            throw new IllegalArgumentException("cellSize muss positiv sein");
        }
        this.cellSize = cellSize;
    }

    /**
     * Fügt eine Entität ein oder verschiebt/aktualisiert sie.
     *
     * @param id        Entitäts-ID
     * @param x         Position X
     * @param y         Position Y
     * @param groupMask Sichtbarkeitsgruppen
     * @param priority  Basispriorität (größer = häufiger)
     * @param payload   Nutzdaten
     */
    public void put(int id, float x, float y, int groupMask, float priority, byte[] payload) {
        remove(id);
        entries.put(id, new Entry(id, x, y, groupMask, priority, payload.clone()));
        cells.computeIfAbsent(cellKey(cellOf(x), cellOf(y)), k -> new HashSet<>()).add(id);
    }

    /**
     * Entfernt eine Entität.
     *
     * @param id Entitäts-ID
     */
    public void remove(int id) {
        Entry old = entries.remove(id);
        if (old != null) {
            long key = cellKey(cellOf(old.x()), cellOf(old.y()));
            Set<Integer> cell = cells.get(key);
            cell.remove(id);
            if (cell.isEmpty()) {
                cells.remove(key);
            }
        }
    }

    /**
     * Setzt oder aktualisiert den Betrachter eines Clients.
     *
     * @param clientId  Client
     * @param x         Position X
     * @param y         Position Y
     * @param radius    Sichtradius
     * @param groupMask sichtbare Gruppen (Bitmaske)
     */
    public void setViewer(int clientId, float x, float y, float radius, int groupMask) {
        viewers.put(clientId, new Viewer(x, y, radius, groupMask));
        accumulators.computeIfAbsent(clientId, k -> new HashMap<>());
    }

    /**
     * Entfernt einen Client samt Akkumulatoren.
     *
     * @param clientId Client
     */
    public void removeViewer(int clientId) {
        viewers.remove(clientId);
        accumulators.remove(clientId);
    }

    /**
     * Relevante Entitäten eines Clients: innerhalb des Radius (Kreis) und mit gemeinsamer Sichtbarkeitsgruppe.
     *
     * @param clientId Client
     * @return aufsteigend sortierte Entitäts-IDs
     * @throws IllegalArgumentException bei unbekanntem Client
     */
    public int[] relevant(int clientId) {
        Viewer v = viewer(clientId);
        List<Integer> out = new ArrayList<>();
        int minCx = cellOf(v.x() - v.radius());
        int maxCx = cellOf(v.x() + v.radius());
        int minCy = cellOf(v.y() - v.radius());
        int maxCy = cellOf(v.y() + v.radius());
        float r2 = v.radius() * v.radius();
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cy = minCy; cy <= maxCy; cy++) {
                Set<Integer> cell = cells.get(cellKey(cx, cy));
                if (cell == null) {
                    continue;
                }
                for (int id : cell) {
                    Entry e = entries.get(id);
                    float dx = e.x() - v.x();
                    float dy = e.y() - v.y();
                    if ((e.groupMask() & v.groupMask()) != 0 && dx * dx + dy * dy <= r2) {
                        out.add(id);
                    }
                }
            }
        }
        int[] ids = out.stream().mapToInt(Integer::intValue).toArray();
        Arrays.sort(ids);
        return ids;
    }

    /**
     * Wählt für einen Tick die zu sendenden Entitäten unter einem Byte-Budget (Prioritätsakkumulation).
     *
     * @param clientId    Client
     * @param budgetBytes Budget der serialisierten Aktualisierung in Bytes
     * @return Auswahl; gewählte Entitäten werden zurückgesetzt, übrige akkumulieren weiter
     */
    public Selection select(int clientId, int budgetBytes) {
        Viewer v = viewer(clientId);
        Map<Integer, Float> acc = accumulators.get(clientId);
        int[] rel = relevant(clientId);
        Set<Integer> relSet = new HashSet<>();
        for (int id : rel) {
            relSet.add(id);
            Entry e = entries.get(id);
            float dist = (float) Math.hypot(e.x() - v.x(), e.y() - v.y());
            acc.merge(id, e.priority() / (1f + dist / cellSize), Float::sum);
        }
        acc.keySet().retainAll(relSet);
        List<Integer> order = new ArrayList<>(relSet);
        order.sort((a, b) -> {
            int c = Float.compare(acc.get(b), acc.get(a));
            return c != 0 ? c : Integer.compare(a, b);
        });
        List<Integer> chosen = new ArrayList<>();
        int bytes = 4;
        for (int id : order) {
            int size = entryBytes(entries.get(id));
            if (bytes + size > budgetBytes) {
                continue;
            }
            bytes += size;
            chosen.add(id);
            acc.put(id, 0f);
        }
        return new Selection(chosen.stream().mapToInt(Integer::intValue).toArray(), bytes);
    }

    /**
     * Serialisiert eine Aktualisierung (Anzahl, je Entität ID, Position und Nutzdaten).
     *
     * @param entityIds Entitäten
     * @return Bytes
     */
    public byte[] encode(int[] entityIds) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(entityIds.length);
            for (int id : entityIds) {
                Entry e = entries.get(id);
                out.writeInt(id);
                out.writeFloat(e.x());
                out.writeFloat(e.y());
                out.writeShort(e.payload().length);
                out.write(e.payload());
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    /**
     * Alle Entitäten in ID-Reihenfolge (zum Vergleich mit einem Brute-Force-Orakel).
     *
     * @return Kopie der Einträge
     */
    public Map<Integer, Entry> entries() {
        return new TreeMap<>(entries);
    }

    /**
     * Anzahl der Entitäten.
     *
     * @return Anzahl
     */
    public int size() {
        return entries.size();
    }

    private static int entryBytes(Entry e) {
        return 4 + 4 + 4 + 2 + e.payload().length;
    }

    private Viewer viewer(int clientId) {
        Viewer v = viewers.get(clientId);
        if (v == null) {
            throw new IllegalArgumentException("Unbekannter Client " + clientId);
        }
        return v;
    }

    private int cellOf(float coordinate) {
        return (int) Math.floor(coordinate / cellSize);
    }

    private static long cellKey(int cx, int cy) {
        return ((long) cx << 32) | (cy & 0xFFFFFFFFL);
    }
}
