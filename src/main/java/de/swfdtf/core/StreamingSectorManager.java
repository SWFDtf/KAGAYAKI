package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;

/**
 * Streaming-Sektor-Lifecycle-Manager mit LRU-VRAM-Budgetierung ({@code #1649}).
 *
 * <p>Räumliche 3D-Zellen ({@link Sector}) durchlaufen {@code UNLOADED → LOADING → PENDING_UPLOAD → RESIDENT}.
 * Das Laden der CPU-Daten läuft asynchron auf einem {@link Executor}; der GPU-Upload und jede Freigabe erfolgen
 * ausschließlich in {@link #update(float, float, float)} auf dem Render-Thread. Vor jedem Upload wird das
 * VRAM-Budget geprüft: reicht es nicht, werden zuerst nicht mehr benötigte Sektoren in LRU-Reihenfolge und danach
 * weiter entfernte benötigte Sektoren entladen; passt der Sektor dann immer noch nicht, wird der Upload
 * zurückgestellt. Die belegte Summe überschreitet das Budget dadurch zu keinem Zeitpunkt.</p>
 */
public final class StreamingSectorManager {

    /**
     * Räumliche Zelle mit ihrem VRAM-Bedarf.
     *
     * @param id        eindeutige Sektor-ID
     * @param x         Zentrum X
     * @param y         Zentrum Y
     * @param z         Zentrum Z
     * @param vramBytes GPU-Speicherbedarf in Bytes
     */
    public record Sector(int id, float x, float y, float z, long vramBytes) {
        /** Prüft den Speicherbedarf. */
        public Sector {
            if (vramBytes <= 0) {
                throw new IllegalArgumentException("vramBytes muss > 0 sein");
            }
        }
    }

    /** Lebenszyklus-Zustand eines Sektors. */
    public enum State {
        /** Nicht geladen. */
        UNLOADED,
        /** CPU-Daten werden asynchron geladen. */
        LOADING,
        /** CPU-Daten liegen bereit, Upload wartet auf Budget. */
        PENDING_UPLOAD,
        /** Im VRAM. */
        RESIDENT
    }

    /** Lade-/Upload-Schnittstelle zur Ressourcenschicht. */
    public interface SectorBackend {
        /**
         * Lädt die CPU-Daten eines Sektors (läuft auf einem Worker-Thread).
         *
         * @param sector Sektor
         * @return CPU-seitige Daten
         * @throws Exception bei Ladefehlern
         */
        Object loadCpu(Sector sector) throws Exception;

        /**
         * Lädt die Daten auf die GPU (Render-Thread); belegt {@link Sector#vramBytes()}.
         *
         * @param sector  Sektor
         * @param cpuData Ergebnis von {@link #loadCpu(Sector)}
         */
        void upload(Sector sector, Object cpuData);

        /**
         * Gibt den VRAM eines Sektors frei (Render-Thread).
         *
         * @param sector Sektor
         */
        void release(Sector sector);
    }

    private record Loaded(int id, Object data, Throwable error) {
    }

    private final Map<Integer, Sector> sectors = new LinkedHashMap<>();
    private final Map<Integer, State> states = new HashMap<>();
    private final Map<Integer, Object> pendingData = new HashMap<>();
    private final Map<Integer, Long> lastUsedFrame = new HashMap<>();
    private final Queue<Loaded> completed = new ConcurrentLinkedQueue<>();
    private final long budgetBytes;
    private final float loadRadius;
    private final Executor executor;
    private final SectorBackend backend;
    private long residentBytes;
    private long peakBytes;
    private long frame;
    private long evictions;
    private long deferredUploads;

    /**
     * Erzeugt den Manager.
     *
     * @param sectors     alle Sektoren der Welt
     * @param budgetBytes VRAM-Budget in Bytes
     * @param loadRadius  Radius um die Kamera, innerhalb dessen Sektoren benötigt werden
     * @param executor    Executor für asynchrones CPU-Laden
     * @param backend     Lade-/Upload-Schnittstelle
     */
    public StreamingSectorManager(List<Sector> sectors, long budgetBytes, float loadRadius, Executor executor,
                                  SectorBackend backend) {
        if (budgetBytes <= 0 || loadRadius <= 0) {
            throw new IllegalArgumentException("budgetBytes und loadRadius müssen > 0 sein");
        }
        this.budgetBytes = budgetBytes;
        this.loadRadius = loadRadius;
        this.executor = Objects.requireNonNull(executor, "executor");
        this.backend = Objects.requireNonNull(backend, "backend");
        for (Sector s : sectors) {
            if (this.sectors.put(s.id(), s) != null) {
                throw new IllegalArgumentException("Doppelte Sektor-ID " + s.id());
            }
            states.put(s.id(), State.UNLOADED);
        }
    }

    /**
     * Ein Frame des Streamings (Render-Thread): übernimmt fertige Ladevorgänge, startet neue, lädt unter
     * Budget-Einhaltung hoch und entlädt nach LRU.
     *
     * @param camX Kamera X
     * @param camY Kamera Y
     * @param camZ Kamera Z
     */
    public void update(float camX, float camY, float camZ) {
        frame++;
        for (Loaded l; (l = completed.poll()) != null; ) {
            if (states.get(l.id()) != State.LOADING) {
                continue;
            }
            if (l.error() != null) {
                states.put(l.id(), State.UNLOADED);
            } else {
                pendingData.put(l.id(), l.data());
                states.put(l.id(), State.PENDING_UPLOAD);
            }
        }
        List<Sector> wanted = new ArrayList<>();
        for (Sector s : sectors.values()) {
            if (distance(s, camX, camY, camZ) <= loadRadius && s.vramBytes() <= budgetBytes) {
                wanted.add(s);
                lastUsedFrame.put(s.id(), frame);
            }
        }
        wanted.sort(Comparator.comparingDouble(s -> distance(s, camX, camY, camZ)));
        // Nicht mehr benötigte, noch nicht hochgeladene Daten verwerfen
        for (Map.Entry<Integer, State> e : states.entrySet()) {
            if (e.getValue() == State.PENDING_UPLOAD && lastUsedFrame.getOrDefault(e.getKey(), 0L) != frame) {
                pendingData.remove(e.getKey());
                e.setValue(State.UNLOADED);
            }
        }
        for (Sector s : wanted) {
            State st = states.get(s.id());
            if (st == State.UNLOADED) {
                states.put(s.id(), State.LOADING);
                executor.execute(() -> {
                    try {
                        completed.add(new Loaded(s.id(), backend.loadCpu(s), null));
                    } catch (Throwable t) {
                        completed.add(new Loaded(s.id(), null, t));
                    }
                });
            } else if (st == State.PENDING_UPLOAD) {
                tryUpload(s, camX, camY, camZ);
            }
        }
    }

    private void tryUpload(Sector s, float camX, float camY, float camZ) {
        if (residentBytes + s.vramBytes() > budgetBytes) {
            List<Sector> victims = new ArrayList<>();
            for (Sector r : sectors.values()) {
                if (states.get(r.id()) == State.RESIDENT) {
                    victims.add(r);
                }
            }
            double myDistance = distance(s, camX, camY, camZ);
            // 1. LRU: nicht mehr benötigte zuerst (ältester letzter Gebrauch), 2. benötigte, aber weiter entfernte
            victims.removeIf(r -> lastUsedFrame.getOrDefault(r.id(), 0L) == frame
                    && distance(r, camX, camY, camZ) <= myDistance);
            victims.sort(Comparator.<Sector>comparingLong(r -> lastUsedFrame.getOrDefault(r.id(), 0L))
                    .thenComparing(Comparator.<Sector>comparingDouble(r -> distance(r, camX, camY, camZ))
                            .reversed()));
            long reclaimable = victims.stream().mapToLong(Sector::vramBytes).sum();
            if (residentBytes - reclaimable + s.vramBytes() > budgetBytes) {
                deferredUploads++;
                return;
            }
            for (Sector v : victims) {
                if (residentBytes + s.vramBytes() <= budgetBytes) {
                    break;
                }
                evict(v);
            }
        }
        if (residentBytes + s.vramBytes() > budgetBytes) {
            throw new IllegalStateException("VRAM-Budget-Invariante verletzt");
        }
        residentBytes += s.vramBytes();
        peakBytes = Math.max(peakBytes, residentBytes);
        backend.upload(s, pendingData.remove(s.id()));
        states.put(s.id(), State.RESIDENT);
    }

    private void evict(Sector s) {
        backend.release(s);
        residentBytes -= s.vramBytes();
        states.put(s.id(), State.UNLOADED);
        evictions++;
    }

    private static double distance(Sector s, float x, float y, float z) {
        double dx = s.x() - x;
        double dy = s.y() - y;
        double dz = s.z() - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * Gibt alle residenten Sektoren frei (Render-Thread).
     */
    public void releaseAll() {
        for (Sector s : sectors.values()) {
            if (states.get(s.id()) == State.RESIDENT) {
                evict(s);
            }
        }
    }

    /**
     * Liefert den Zustand eines Sektors.
     *
     * @param id Sektor-ID
     * @return Zustand
     */
    public State state(int id) {
        State s = states.get(id);
        if (s == null) {
            throw new IllegalArgumentException("Unbekannter Sektor " + id);
        }
        return s;
    }

    /**
     * Liefert die aktuell belegten VRAM-Bytes.
     *
     * @return belegte Bytes
     */
    public long residentBytes() {
        return residentBytes;
    }

    /**
     * Liefert den bisherigen Höchststand der VRAM-Belegung.
     *
     * @return Höchststand in Bytes
     */
    public long peakBytes() {
        return peakBytes;
    }

    /**
     * Liefert das VRAM-Budget.
     *
     * @return Budget in Bytes
     */
    public long budgetBytes() {
        return budgetBytes;
    }

    /**
     * Liefert die Anzahl bisheriger Entladungen.
     *
     * @return Entladungen
     */
    public long evictions() {
        return evictions;
    }

    /**
     * Liefert die Anzahl wegen Budget zurückgestellter Uploads.
     *
     * @return zurückgestellte Uploads
     */
    public long deferredUploads() {
        return deferredUploads;
    }
}
