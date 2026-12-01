package de.swfdtf.state;

import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Epoch-Based Reclamation für verwaiste Copy-on-Write-Blöcke ({@code #2230}).
 *
 * <p>Leser betreten mit {@link #pin()} einen kritischen Abschnitt und veröffentlichen dabei die aktuelle
 * globale Epoche. Schreiber hängen eine alte Version zuerst aus (z. B. per CAS) und übergeben deren
 * Freigabe-Aktion an {@link #retire(Runnable)}. Die globale Epoche rückt nur vor, wenn alle aktiven Leser
 * die aktuelle Epoche beobachtet haben; ein in Epoche {@code e} zurückgezogener Block wird erst ab globaler
 * Epoche {@code e + 2} freigegeben – dann kann kein Leser mehr eine Referenz darauf halten. Freigaben laufen
 * inkrementell im Thread des Aufrufers ({@code tryLock}, kein Stop-the-World, Leser werden nie blockiert).</p>
 *
 * <p>Geeignet für {@link CowArena.Buffer}-Versionen ({@code Buffer::release}) und HAMT-Wurzeln
 * ({@link PersistentStateTrie}). Die Klasse ist threadsicher; Guards sind pro Thread verschachtelbar.</p>
 */
public final class EpochReclaimer {

    private static final long INACTIVE = -1L;
    private static final int RECLAIM_INTERVAL = 64;

    private final AtomicLong globalEpoch = new AtomicLong();
    private final CopyOnWriteArrayList<Participant> participants = new CopyOnWriteArrayList<>();
    private final ThreadLocal<Participant> local = ThreadLocal.withInitial(this::register);
    private final ConcurrentLinkedQueue<Retired> limbo = new ConcurrentLinkedQueue<>();
    private final ReentrantLock reclaimLock = new ReentrantLock();
    private final AtomicLong retired = new AtomicLong();
    private final AtomicLong reclaimed = new AtomicLong();

    /** Erzeugt einen Reclaimer in Epoche 0. */
    public EpochReclaimer() {
    }

    /**
     * Kritischer Leseabschnitt; per try-with-resources schließen.
     */
    public final class Guard implements AutoCloseable {
        private final Participant participant;

        private Guard(Participant participant) {
            this.participant = participant;
        }

        /** Verlässt den kritischen Abschnitt. */
        @Override
        public void close() {
            if (--participant.depth == 0) {
                participant.epoch = INACTIVE;
            }
        }
    }

    /**
     * Betritt einen kritischen Abschnitt; innerhalb dürfen veröffentlichte Versionen gelesen werden.
     *
     * @return Guard
     */
    public Guard pin() {
        Participant p = local.get();
        if (p.depth++ == 0) {
            long e;
            do {
                e = globalEpoch.get();
                p.epoch = e;
            } while (globalEpoch.get() != e);
        }
        return new Guard(p);
    }

    /**
     * Übergibt die Freigabe eines bereits ausgehängten Blocks; sie läuft, sobald kein Leser ihn mehr sehen kann.
     *
     * @param reclaim Freigabe-Aktion (genau einmal ausgeführt)
     */
    public void retire(Runnable reclaim) {
        limbo.add(new Retired(globalEpoch.get(), reclaim));
        if (retired.incrementAndGet() % RECLAIM_INTERVAL == 0) {
            reclaim();
        }
    }

    /**
     * Versucht, die globale Epoche vorzurücken.
     *
     * @return {@code true}, wenn vorgerückt wurde
     */
    public boolean tryAdvance() {
        long e = globalEpoch.get();
        for (Participant p : participants) {
            long pe = p.epoch;
            if (pe != INACTIVE && pe != e) {
                return false;
            }
        }
        return globalEpoch.compareAndSet(e, e + 1);
    }

    /**
     * Rückt die Epoche wenn möglich vor und gibt alle sicher freigebbaren Blöcke frei (nicht blockierend).
     *
     * @return Anzahl in diesem Aufruf freigegebener Blöcke
     */
    public int reclaim() {
        tryAdvance();
        if (!reclaimLock.tryLock()) {
            return 0;
        }
        try {
            long safe = globalEpoch.get() - 2;
            int freed = 0;
            Iterator<Retired> it = limbo.iterator();
            while (it.hasNext()) {
                Retired r = it.next();
                if (r.epoch() <= safe) {
                    it.remove();
                    r.action().run();
                    freed++;
                }
            }
            reclaimed.addAndGet(freed);
            return freed;
        } finally {
            reclaimLock.unlock();
        }
    }

    /**
     * Gibt in einer Ruhephase (keine aktiven Leser) alle ausstehenden Blöcke frei.
     *
     * @return Anzahl freigegebener Blöcke
     */
    public int drain() {
        int total = 0;
        for (int i = 0; i < 4 && !limbo.isEmpty(); i++) {
            total += reclaim();
        }
        return total;
    }

    /**
     * Liefert die aktuelle globale Epoche.
     *
     * @return Epoche
     */
    public long epoch() {
        return globalEpoch.get();
    }

    /**
     * Liefert die Anzahl bisher zurückgezogener Blöcke.
     *
     * @return zurückgezogene Blöcke
     */
    public long retiredCount() {
        return retired.get();
    }

    /**
     * Liefert die Anzahl bisher freigegebener Blöcke.
     *
     * @return freigegebene Blöcke
     */
    public long reclaimedCount() {
        return reclaimed.get();
    }

    /**
     * Liefert die Anzahl zurückgezogener, noch nicht freigegebener Blöcke.
     *
     * @return ausstehende Blöcke
     */
    public int pendingCount() {
        return limbo.size();
    }

    private Participant register() {
        Participant p = new Participant();
        participants.add(p);
        return p;
    }

    /** Pro-Thread-Zustand eines Lesers. */
    private static final class Participant {
        private volatile long epoch = INACTIVE;
        private int depth;
    }

    private record Retired(long epoch, Runnable action) {
    }
}
