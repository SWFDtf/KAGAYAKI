package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hierarchischer Key-Value-Speicher einer Scope-Ebene ({@code #4423}). Jedes Blackboard kennt seine Eltern
 * ({@code ENTITY -> SQUAD -> FACTION -> GLOBAL}) über ein nach Scope indiziertes Array; ein Schlüssel wird immer im
 * Blackboard seines Heimat-Scopes gelesen und geschrieben. Dadurch sind Lesen und Schreiben O(1): ein Array-Zugriff
 * für die Ebene und einer für den Wert. Änderungen setzen Bits einer Dirty-Maske und benachrichtigen Listener, deren
 * Bitmaske den Schlüssel enthält.
 */
public final class Blackboard {

    /** Listener für Wertänderungen. */
    @FunctionalInterface
    public interface ChangeListener {

        /**
         * Wird nach einer Wertänderung aufgerufen.
         *
         * @param board Blackboard, in dem der Wert gespeichert ist
         * @param key   geänderter Schlüssel
         */
        void onChanged(Blackboard board, BlackboardKey<?> key);
    }

    private record Subscription(long[] mask, ChangeListener listener) {
    }

    private final BlackboardScope scope;
    private final Blackboard[] byScope = new Blackboard[BlackboardScope.values().length];
    private final Object[] values;
    private final long[] dirty;
    private final List<Subscription> listeners = new ArrayList<>();

    /**
     * Erzeugt ein Blackboard.
     *
     * @param registry Registry (wird dabei versiegelt)
     * @param scope    Scope dieses Blackboards
     * @param parent   Eltern-Blackboard mit allgemeinerem Scope oder {@code null}
     */
    public Blackboard(BlackboardRegistry registry, BlackboardScope scope, Blackboard parent) {
        this.scope = Objects.requireNonNull(scope, "scope");
        int size = registry.seal();
        this.values = new Object[size];
        this.dirty = new long[(size + 63) >>> 6];
        if (parent != null) {
            if (parent.scope.ordinal() <= scope.ordinal()) {
                throw new IllegalArgumentException("parent scope must be more general than " + scope);
            }
            if (parent.values.length != size) {
                throw new IllegalArgumentException("parent uses a different registry");
            }
            System.arraycopy(parent.byScope, 0, byScope, 0, byScope.length);
        }
        byScope[scope.ordinal()] = this;
    }

    /**
     * Scope dieses Blackboards.
     *
     * @return Scope
     */
    public BlackboardScope scope() {
        return scope;
    }

    /**
     * Liest einen Wert (aus diesem oder einem geerbten Blackboard).
     *
     * @param key Schlüssel
     * @param <T> Werttyp
     * @return Wert oder Vorgabewert
     */
    @SuppressWarnings("unchecked")
    public <T> T get(BlackboardKey<T> key) {
        Object v = owner(key).values[key.id()];
        return v != null ? (T) v : key.defaultValue();
    }

    /**
     * Prüft, ob ein Wert explizit gesetzt ist.
     *
     * @param key Schlüssel
     * @return {@code true}, wenn gesetzt
     */
    public boolean contains(BlackboardKey<?> key) {
        return owner(key).values[key.id()] != null;
    }

    /**
     * Schreibt einen Wert in das Blackboard des Heimat-Scopes. Der Typ wird zur Laufzeit zusätzlich geprüft
     * (Schutz gegen Raw-Type-Umgehung).
     *
     * @param key   Schlüssel
     * @param value Wert ({@code null} entfernt den Wert)
     * @param <T>   Werttyp
     */
    public <T> void set(BlackboardKey<T> key, T value) {
        Blackboard target = owner(key);
        int id = key.id();
        Object old = target.values[id];
        if (value != null && value.getClass() != key.type()) {
            key.type().cast(value);
        }
        target.values[id] = value;
        if (!Objects.equals(old, value)) {
            target.dirty[id >>> 6] |= 1L << (id & 63);
            if (!target.listeners.isEmpty()) {
                target.notifyListeners(key);
            }
        }
    }

    /**
     * Entfernt einen Wert.
     *
     * @param key Schlüssel
     */
    public void remove(BlackboardKey<?> key) {
        set(key, null);
    }

    /**
     * Registriert einen Listener für alle Schlüssel der Maske (Schlüssel dieses Scopes).
     *
     * @param listener Listener
     * @param keys     beobachtete Schlüssel
     */
    public void addListener(ChangeListener listener, BlackboardKey<?>... keys) {
        long[] mask = new long[dirty.length];
        for (BlackboardKey<?> key : keys) {
            mask[key.id() >>> 6] |= key.maskBit();
        }
        listeners.add(new Subscription(mask, Objects.requireNonNull(listener, "listener")));
    }

    /**
     * Prüft und löscht das Dirty-Bit eines Schlüssels (im Blackboard seines Heimat-Scopes).
     *
     * @param key Schlüssel
     * @return {@code true}, wenn seit der letzten Abfrage geändert
     */
    public boolean consumeChanged(BlackboardKey<?> key) {
        Blackboard target = owner(key);
        int id = key.id();
        long bit = 1L << (id & 63);
        boolean changed = (target.dirty[id >>> 6] & bit) != 0;
        target.dirty[id >>> 6] &= ~bit;
        return changed;
    }

    /**
     * Kopie der Dirty-Bitmaske dieses Blackboards.
     *
     * @return Maskenwörter
     */
    public long[] dirtyMask() {
        return dirty.clone();
    }

    private void notifyListeners(BlackboardKey<?> key) {
        int word = key.id() >>> 6;
        long bit = key.maskBit();
        for (Subscription s : listeners) {
            if ((s.mask()[word] & bit) != 0) {
                s.listener().onChanged(this, key);
            }
        }
    }

    private Blackboard owner(BlackboardKey<?> key) {
        Blackboard b = byScope[key.scope().ordinal()];
        if (b == null) {
            throw new IllegalStateException("scope " + key.scope() + " of key " + key.name()
                    + " not reachable from " + scope);
        }
        return b;
    }
}
