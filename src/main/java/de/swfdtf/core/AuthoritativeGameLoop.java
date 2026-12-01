package de.swfdtf.core;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;
import java.util.concurrent.locks.LockSupport;

/**
 * Server-autoritative Spielsitzung ({@code #5045}): headless Serverloop mit festem Tick, Eingabe-Warteschlange
 * je Client und Snapshot-Versand nach Relevanz.
 *
 * <ul>
 *   <li><b>Fester Tick:</b> {@link #run(long)} plant jeden Tick auf die absolute Frist {@code start + n·Periode}
 *   und schläft dazwischen per {@link LockSupport#parkNanos(long)} (kein Spinnen, damit der Server wenig CPU
 *   belegt). Verspätete Ticks werden ohne Drift nachgeholt; {@link Stats} meldet Rate, Verspätung und
 *   Thread-CPU-Zeit.</li>
 *   <li><b>Eingaben:</b> {@link #submitInput(int, long, int, float, float)} ist thread-sicher (Netzwerk-Threads)
 *   und legt die Eingabe in den begrenzten Primitiv-Ringpuffer des Clients; der Tick wendet alle Eingaben mit
 *   {@code inputTick ≤ aktueller Tick} in Ankunftsreihenfolge an. Überlauf verwirft die neue Eingabe und zählt
 *   sie.</li>
 *   <li><b>Relevanz:</b> Pro Client werden Entitäten innerhalb von {@code relevanceRadius} um seine Fokus-Entität
 *   in jedem Tick, alle übrigen nur jeden {@code farUpdateInterval}-ten Tick (gestaffelt nach Entitäts-ID)
 *   berücksichtigt; überschreitet das {@code maxEntitiesPerSnapshot}, gewinnen die nächsten (Quickselect).</li>
 *   <li><b>Snapshot-Format:</b> {@code long tick, int count}, dann je Entität die Bytes aus
 *   {@link Simulation#writeEntity(int, ByteBuffer)} (Little Endian). Der Puffer wird wiederverwendet; die
 *   {@link SnapshotSink} muss ihn vor der Rückkehr kopieren/versenden.</li>
 * </ul>
 */
public final class AuthoritativeGameLoop {

    /** Spielsimulation, die der Server autoritativ fortschreibt (nur vom Server-Thread aufgerufen). */
    public interface Simulation {
        /**
         * Wendet eine Client-Eingabe an.
         *
         * @param clientId Client
         * @param input    wiederverwendete Eingabe (nicht speichern)
         */
        void applyInput(int clientId, Input input);

        /**
         * Schreitet die Welt um einen Tick fort.
         *
         * @param tick         Tick-Nummer
         * @param dtSeconds    feste Tickdauer
         */
        void step(long tick, double dtSeconds);

        /**
         * Anzahl der Entitäten.
         *
         * @return Anzahl
         */
        int entityCount();

        /**
         * X-Position einer Entität.
         *
         * @param entity Index
         * @return X
         */
        float entityX(int entity);

        /**
         * Y-Position einer Entität.
         *
         * @param entity Index
         * @return Y
         */
        float entityY(int entity);

        /**
         * Fokus-Entität (Avatar) eines Clients.
         *
         * @param clientId Client
         * @return Entitätsindex
         */
        int focusEntity(int clientId);

        /**
         * Serialisiert eine Entität in den Snapshot.
         *
         * @param entity Index
         * @param out    Zielpuffer
         */
        void writeEntity(int entity, ByteBuffer out);

        /**
         * Maximale Bytes je serialisierter Entität.
         *
         * @return Bytes
         */
        int maxEntityBytes();
    }

    /** Empfänger der Snapshots (Transport). */
    @FunctionalInterface
    public interface SnapshotSink {
        /**
         * Versendet einen Snapshot.
         *
         * @param clientId Client
         * @param tick     Tick
         * @param snapshot Puffer (Position 0 bis Limit), nur bis zur Rückkehr gültig
         */
        void send(int clientId, long tick, ByteBuffer snapshot);
    }

    /** Wiederverwendete Eingabe eines Clients. */
    public static final class Input {
        /** Tick, für den die Eingabe bestimmt ist. */
        public long tick;
        /** Tasten-Bitmaske. */
        public int buttons;
        /** Bewegung X in {@code [-1, 1]}. */
        public float moveX;
        /** Bewegung Y in {@code [-1, 1]}. */
        public float moveY;

        /** Erzeugt eine leere Eingabe. */
        public Input() {
        }
    }

    /**
     * Konfiguration.
     *
     * @param tickHz                 Tickrate (&gt; 0)
     * @param maxClients             maximale Clients (&gt; 0)
     * @param inputQueueCapacity     Kapazität der Eingabe-Warteschlange je Client (&gt; 0)
     * @param relevanceRadius        Radius für Voll-Updates (&gt; 0)
     * @param maxEntitiesPerSnapshot Obergrenze je Snapshot (&gt; 0)
     * @param farUpdateInterval      Takt für entfernte Entitäten in Ticks (≥ 1)
     */
    public record Config(double tickHz, int maxClients, int inputQueueCapacity, float relevanceRadius,
                         int maxEntitiesPerSnapshot, int farUpdateInterval) {
        /**
         * Validierender Konstruktor.
         *
         * @param tickHz                 Tickrate
         * @param maxClients             Clients
         * @param inputQueueCapacity     Kapazität
         * @param relevanceRadius        Radius
         * @param maxEntitiesPerSnapshot Obergrenze
         * @param farUpdateInterval      Takt
         */
        public Config {
            if (!(tickHz > 0) || maxClients <= 0 || inputQueueCapacity <= 0 || !(relevanceRadius > 0)
                    || maxEntitiesPerSnapshot <= 0 || farUpdateInterval < 1) {
                throw new IllegalArgumentException("ungültige Server-Konfiguration");
            }
        }

        /**
         * Standardkonfiguration: 60 Hz, 64 Clients, 32 Eingaben, Radius 50, 64 Entitäten, entfernte alle 10 Ticks.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(60.0, 64, 32, 50f, 64, 10);
        }
    }

    /**
     * Laufzeitstatistik.
     *
     * @param ticks              ausgeführte Ticks
     * @param wallNanos          Wanduhrzeit des Laufs
     * @param cpuNanos           CPU-Zeit des Server-Threads im Lauf ({@code -1}, wenn nicht messbar)
     * @param maxLatenessNanos   größte Verspätung eines Tickstarts gegenüber seiner Frist
     * @param lateTicks          Ticks, die mehr als eine Periode zu spät starteten
     * @param snapshotsSent      versendete Snapshots
     * @param entitiesSent       versendete Entitätseinträge
     * @param inputsApplied      angewendete Eingaben
     * @param inputsDropped      wegen Überlauf verworfene Eingaben
     */
    public record Stats(long ticks, long wallNanos, long cpuNanos, long maxLatenessNanos, long lateTicks,
                        long snapshotsSent, long entitiesSent, long inputsApplied, long inputsDropped) {

        /**
         * Erreichte Tickrate.
         *
         * @return Ticks pro Sekunde
         */
        public double achievedHz() {
            return wallNanos <= 0 ? 0 : ticks * 1e9 / wallNanos;
        }

        /**
         * Anteil eines CPU-Kerns.
         *
         * @return CPU-Zeit / Wanduhrzeit ({@code -1}, wenn nicht messbar)
         */
        public double coreUtilization() {
            return cpuNanos < 0 || wallNanos <= 0 ? -1 : (double) cpuNanos / wallNanos;
        }
    }

    /** Eingabe-Ringpuffer eines Clients (Primitiv-Arrays, durch {@code this} geschützt). */
    private static final class ClientQueue {
        private final long[] ticks;
        private final int[] buttons;
        private final float[] moveX;
        private final float[] moveY;
        private boolean connected;
        private int head;
        private int size;

        ClientQueue(int capacity) {
            ticks = new long[capacity];
            buttons = new int[capacity];
            moveX = new float[capacity];
            moveY = new float[capacity];
        }

        synchronized boolean offer(long tick, int b, float x, float y) {
            if (!connected || size == ticks.length) {
                return false;
            }
            int i = (head + size) % ticks.length;
            ticks[i] = tick;
            buttons[i] = b;
            moveX[i] = x;
            moveY[i] = y;
            size++;
            return true;
        }

        synchronized boolean pollDue(long currentTick, Input out) {
            if (size == 0 || ticks[head] > currentTick) {
                return false;
            }
            out.tick = ticks[head];
            out.buttons = buttons[head];
            out.moveX = moveX[head];
            out.moveY = moveY[head];
            head = (head + 1) % ticks.length;
            size--;
            return true;
        }

        synchronized void setConnected(boolean c) {
            connected = c;
            head = 0;
            size = 0;
        }

        synchronized boolean connected() {
            return connected;
        }
    }

    private final Config config;
    private final Simulation simulation;
    private final SnapshotSink sink;
    private final ClientQueue[] clients;
    private final Input input = new Input();
    private final long periodNanos;
    private final double dtSeconds;
    private ByteBuffer snapshotBuffer = ByteBuffer.allocateDirect(1).order(ByteOrder.LITTLE_ENDIAN);
    private int[] candidates = new int[0];
    private float[] distances = new float[0];
    private volatile boolean stopRequested;
    private long tick;
    private long snapshotsSent;
    private long entitiesSent;
    private long inputsApplied;
    private volatile long inputsDropped;

    /**
     * Erzeugt eine Sitzung.
     *
     * @param config     Konfiguration
     * @param simulation autoritative Simulation
     * @param sink       Snapshot-Transport
     */
    public AuthoritativeGameLoop(Config config, Simulation simulation, SnapshotSink sink) {
        this.config = Objects.requireNonNull(config, "config");
        this.simulation = Objects.requireNonNull(simulation, "simulation");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.clients = new ClientQueue[config.maxClients()];
        for (int i = 0; i < clients.length; i++) {
            clients[i] = new ClientQueue(config.inputQueueCapacity());
        }
        this.periodNanos = Math.round(1e9 / config.tickHz());
        this.dtSeconds = 1.0 / config.tickHz();
    }

    /**
     * Verbindet einen Client.
     *
     * @return Client-ID
     * @throws IllegalStateException wenn alle Plätze belegt sind
     */
    public synchronized int connect() {
        for (int i = 0; i < clients.length; i++) {
            if (!clients[i].connected()) {
                clients[i].setConnected(true);
                return i;
            }
        }
        throw new IllegalStateException("Server voll (" + clients.length + " Clients)");
    }

    /**
     * Trennt einen Client und verwirft seine offenen Eingaben.
     *
     * @param clientId Client
     */
    public synchronized void disconnect(int clientId) {
        clients[clientId].setConnected(false);
    }

    /**
     * Nimmt eine Eingabe entgegen (thread-sicher).
     *
     * @param clientId Client
     * @param forTick  Ziel-Tick
     * @param buttons  Tasten
     * @param moveX    Bewegung X
     * @param moveY    Bewegung Y
     * @return {@code false}, wenn verworfen (nicht verbunden oder Warteschlange voll)
     */
    public boolean submitInput(int clientId, long forTick, int buttons, float moveX, float moveY) {
        if (clientId < 0 || clientId >= clients.length) {
            return false;
        }
        boolean ok = clients[clientId].offer(forTick, buttons, moveX, moveY);
        if (!ok) {
            synchronized (this) {
                inputsDropped++;
            }
        }
        return ok;
    }

    /**
     * Aktueller Tick (Anzahl ausgeführter Ticks).
     *
     * @return Tick
     */
    public long tick() {
        return tick;
    }

    /** Fordert das Ende von {@link #run(long)} nach dem laufenden Tick an (thread-sicher). */
    public void stop() {
        stopRequested = true;
    }

    /**
     * Führt genau einen Tick aus (Eingaben → Simulation → Snapshots). Nur vom Server-Thread aufrufen.
     */
    public void runTick() {
        long t = tick;
        for (int c = 0; c < clients.length; c++) {
            ClientQueue q = clients[c];
            while (q.pollDue(t, input)) {
                simulation.applyInput(c, input);
                inputsApplied++;
            }
        }
        simulation.step(t, dtSeconds);
        int n = simulation.entityCount();
        ensureCapacity(n);
        for (int c = 0; c < clients.length; c++) {
            if (clients[c].connected()) {
                sendSnapshot(c, t, n);
            }
        }
        tick = t + 1;
    }

    private void ensureCapacity(int entities) {
        if (candidates.length < entities) {
            candidates = new int[entities];
            distances = new float[entities];
        }
        int bytes = 12 + Math.min(entities, config.maxEntitiesPerSnapshot()) * simulation.maxEntityBytes();
        if (snapshotBuffer.capacity() < bytes) {
            snapshotBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    private void sendSnapshot(int clientId, long t, int n) {
        int focus = simulation.focusEntity(clientId);
        float fx = simulation.entityX(focus);
        float fy = simulation.entityY(focus);
        float r2 = config.relevanceRadius() * config.relevanceRadius();
        int far = config.farUpdateInterval();
        int count = 0;
        for (int e = 0; e < n; e++) {
            float dx = simulation.entityX(e) - fx;
            float dy = simulation.entityY(e) - fy;
            float d2 = dx * dx + dy * dy;
            if (d2 <= r2 || (t + e) % far == 0) {
                candidates[count] = e;
                distances[count] = d2;
                count++;
            }
        }
        int limit = config.maxEntitiesPerSnapshot();
        if (count > limit) {
            select(count, limit);
            count = limit;
        }
        ByteBuffer buf = snapshotBuffer.clear();
        buf.putLong(t).putInt(count);
        for (int i = 0; i < count; i++) {
            simulation.writeEntity(candidates[i], buf);
        }
        buf.flip();
        sink.send(clientId, t, buf);
        snapshotsSent++;
        entitiesSent += count;
    }

    /** Quickselect: die {@code k} kleinsten Distanzen nach vorn. */
    private void select(int count, int k) {
        int lo = 0;
        int hi = count - 1;
        while (lo < hi) {
            float pivot = distances[(lo + hi) >>> 1];
            int i = lo;
            int j = hi;
            while (i <= j) {
                while (distances[i] < pivot) {
                    i++;
                }
                while (distances[j] > pivot) {
                    j--;
                }
                if (i <= j) {
                    swap(i, j);
                    i++;
                    j--;
                }
            }
            if (k - 1 <= j) {
                hi = j;
            } else if (k - 1 >= i) {
                lo = i;
            } else {
                return;
            }
        }
    }

    private void swap(int i, int j) {
        float d = distances[i];
        distances[i] = distances[j];
        distances[j] = d;
        int c = candidates[i];
        candidates[i] = candidates[j];
        candidates[j] = c;
    }

    /**
     * Läuft im aufrufenden Thread mit fester Tickrate, bis {@code ticks} Ticks ausgeführt sind oder
     * {@link #stop()} aufgerufen wurde.
     *
     * @param ticks Anzahl Ticks (&gt; 0)
     * @return Statistik dieses Laufs
     */
    public Stats run(long ticks) {
        if (ticks <= 0) {
            throw new IllegalArgumentException("ticks <= 0");
        }
        stopRequested = false;
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        boolean cpuSupported = mx.isCurrentThreadCpuTimeSupported();
        long cpu0 = cpuSupported ? mx.getCurrentThreadCpuTime() : -1;
        long snap0 = snapshotsSent;
        long ent0 = entitiesSent;
        long in0 = inputsApplied;
        long drop0 = inputsDropped;
        long start = System.nanoTime();
        long maxLate = 0;
        long late = 0;
        long done = 0;
        while (done < ticks && !stopRequested) {
            long deadline = start + done * periodNanos;
            long now = System.nanoTime();
            while (now < deadline) {
                LockSupport.parkNanos(deadline - now);
                now = System.nanoTime();
            }
            long lateness = now - deadline;
            maxLate = Math.max(maxLate, lateness);
            if (lateness > periodNanos) {
                late++;
            }
            runTick();
            done++;
        }
        // Lauf endet mit der Frist des nächsten (nicht mehr ausgeführten) Ticks
        long endDeadline = start + done * periodNanos;
        long now = System.nanoTime();
        while (now < endDeadline) {
            LockSupport.parkNanos(endDeadline - now);
            now = System.nanoTime();
        }
        long wall = now - start;
        long cpu = cpuSupported ? mx.getCurrentThreadCpuTime() - cpu0 : -1;
        return new Stats(done, wall, cpu, maxLate, late, snapshotsSent - snap0, entitiesSent - ent0,
                inputsApplied - in0, inputsDropped - drop0);
    }
}
