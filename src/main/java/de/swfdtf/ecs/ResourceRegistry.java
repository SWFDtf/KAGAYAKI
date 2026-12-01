package de.swfdtf.ecs;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Typsichere Singleton-Ressourcen einer {@link EcsWorld} (z. B. {@code Time}, {@code InputState},
 * {@code PhysicsWorld}) mit Read/Write-Lock-Guards ({@code #3436}).
 *
 * <p>Jede Ressource ist genau einmal je Typ registriert und durch ein eigenes {@link ReentrantReadWriteLock}
 * geschützt: {@link #read(Class)} liefert einen geteilten Guard (beliebig viele Leser parallel),
 * {@link #write(Class)} einen exklusiven. Systeme deklarieren ihre Zugriffe per {@link ReadResource} /
 * {@link WriteResource}; der {@link SystemScheduler} legt Leser in denselben Parallel-Batch und serialisiert
 * Schreiber. Die Locks sichern dieselbe Regel zur Laufzeit auch außerhalb des Schedulers ab.</p>
 */
public final class ResourceRegistry {

    private final Map<Class<?>, Slot<?>> slots = new ConcurrentHashMap<>();

    /**
     * Erzeugt eine leere Registry.
     */
    public ResourceRegistry() {
        // leer
    }

    /**
     * Registriert oder ersetzt eine Ressource (exklusiv bezüglich laufender Guards).
     *
     * @param type  Ressourcentyp
     * @param value Wert
     * @param <T>   Ressourcentyp
     */
    public <T> void insert(Class<T> type, T value) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(value, "value must not be null");
        @SuppressWarnings("unchecked")
        Slot<T> slot = (Slot<T>) slots.computeIfAbsent(type, t -> new Slot<>());
        Lock lock = slot.lock.writeLock();
        lock.lock();
        try {
            slot.value = type.cast(value);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Prüft, ob eine Ressource registriert ist.
     *
     * @param type Ressourcentyp
     * @return {@code true}, wenn vorhanden
     */
    public boolean contains(Class<?> type) {
        return slots.containsKey(type);
    }

    /**
     * Öffnet einen geteilten Lese-Guard.
     *
     * @param type Ressourcentyp
     * @param <T>  Ressourcentyp
     * @return Guard (mit try-with-resources schließen)
     * @throws IllegalArgumentException wenn die Ressource fehlt
     */
    public <T> Guard<T> read(Class<T> type) {
        return new Guard<>(slot(type), false);
    }

    /**
     * Öffnet einen exklusiven Schreib-Guard.
     *
     * @param type Ressourcentyp
     * @param <T>  Ressourcentyp
     * @return Guard (mit try-with-resources schließen)
     * @throws IllegalArgumentException wenn die Ressource fehlt
     */
    public <T> Guard<T> write(Class<T> type) {
        return new Guard<>(slot(type), true);
    }

    @SuppressWarnings("unchecked")
    private <T> Slot<T> slot(Class<T> type) {
        Slot<T> slot = (Slot<T>) slots.get(type);
        if (slot == null) {
            throw new IllegalArgumentException("resource not registered: " + type.getName());
        }
        return slot;
    }

    /**
     * Zugriffs-Guard auf eine Ressource; hält bis {@link #close()} das Lese- bzw. Schreib-Lock.
     *
     * @param <T> Ressourcentyp
     */
    public static final class Guard<T> implements AutoCloseable {

        private final Slot<T> slot;
        private final Lock lock;
        private final boolean exclusive;
        private boolean open = true;

        private Guard(Slot<T> slot, boolean exclusive) {
            this.slot = slot;
            this.exclusive = exclusive;
            this.lock = exclusive ? slot.lock.writeLock() : slot.lock.readLock();
            lock.lock();
        }

        /**
         * Liefert die Ressource.
         *
         * @return Wert
         * @throws IllegalStateException wenn der Guard geschlossen ist
         */
        public T get() {
            requireOpen();
            return slot.value;
        }

        /**
         * Ersetzt die Ressource (nur Schreib-Guard).
         *
         * @param value neuer Wert
         * @throws IllegalStateException wenn der Guard geschlossen oder nur lesend ist
         */
        public void set(T value) {
            requireOpen();
            if (!exclusive) {
                throw new IllegalStateException("read guard cannot replace the resource");
            }
            slot.value = Objects.requireNonNull(value, "value must not be null");
        }

        /**
         * Prüft, ob der Guard exklusiv ist.
         *
         * @return {@code true} für Schreib-Guards
         */
        public boolean isExclusive() {
            return exclusive;
        }

        /**
         * Gibt das Lock frei (idempotent).
         */
        @Override
        public void close() {
            if (open) {
                open = false;
                lock.unlock();
            }
        }

        private void requireOpen() {
            if (!open) {
                throw new IllegalStateException("guard is closed");
            }
        }
    }

    private static final class Slot<T> {
        private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        private volatile T value;
    }
}
