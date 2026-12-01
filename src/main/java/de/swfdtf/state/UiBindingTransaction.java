package de.swfdtf.state;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Transaktionales Settings-Binding mit Display-Rollback ({@code #1845}).
 *
 * <p>Formularänderungen werden zunächst nur gesammelt ({@link #set(String, Object)}); {@link #apply(long)}
 * übergibt sie als atomaren Diff-Patch an den Anwender, {@link #discard()} verwirft sie. Berührt ein Patch
 * einen Grafikschlüssel (z. B. Auflösung, Vollbild), startet ein Bestätigungstimer von exakt
 * {@link #CONFIRM_TIMEOUT_NANOS} ns: Ohne {@link #confirm()} stellt {@link #update(long)} ab genau diesem
 * Zeitpunkt den Vorzustand der Grafikschlüssel wieder her (übrige Einstellungen des Patches bleiben gültig).
 * Die Zeit wird als monotone Nanosekunde übergeben, damit die 15,0-s-Grenze ohne Rundungsfehler gilt.</p>
 *
 * <p>Die Klasse ist nicht threadsicher (UI-Thread).</p>
 */
public final class UiBindingTransaction {

    /** Bestätigungsfrist für Grafikwechsel: 15,0 s. */
    public static final long CONFIRM_TIMEOUT_NANOS = 15_000_000_000L;

    /** Zustand der Transaktion. */
    public enum Phase {
        /** Keine ungespeicherten Änderungen. */
        CLEAN,
        /** Formularänderungen gesammelt, noch nicht angewendet. */
        EDITING,
        /** Grafikwechsel angewendet, Bestätigung ausstehend. */
        AWAITING_CONFIRMATION
    }

    /**
     * Atomarer Diff-Patch.
     *
     * @param before alte Werte der geänderten Schlüssel
     * @param after  neue Werte der geänderten Schlüssel
     */
    public record DiffPatch(Map<String, Object> before, Map<String, Object> after) {

        /**
         * Erzeugt unveränderliche Kopien.
         *
         * @param before alte Werte
         * @param after  neue Werte
         */
        public DiffPatch {
            before = Collections.unmodifiableMap(new LinkedHashMap<>(before));
            after = Collections.unmodifiableMap(new LinkedHashMap<>(after));
        }

        /**
         * Prüft, ob der Patch leer ist.
         *
         * @return {@code true} ohne Änderungen
         */
        public boolean isEmpty() {
            return after.isEmpty();
        }
    }

    private final Map<String, Object> committed;
    private final Map<String, Object> pending = new LinkedHashMap<>();
    private final Set<String> displayKeys;
    private final Consumer<DiffPatch> applier;
    private final Map<String, Object> rollbackValues = new LinkedHashMap<>();
    private long confirmDeadline;

    /**
     * Erzeugt eine Transaktion.
     *
     * @param initial     aktuell gültige Einstellungen
     * @param displayKeys Schlüssel, deren Änderung eine Bestätigung verlangt
     * @param applier     wendet Patches an (Anwenden und Rollback)
     */
    public UiBindingTransaction(Map<String, ?> initial, Set<String> displayKeys, Consumer<DiffPatch> applier) {
        this.committed = new LinkedHashMap<>(initial);
        this.displayKeys = Set.copyOf(displayKeys);
        this.applier = Objects.requireNonNull(applier, "applier");
    }

    /**
     * Sammelt eine Formularänderung (ohne sie anzuwenden).
     *
     * @param key   Einstellungsschlüssel
     * @param value neuer Wert
     */
    public void set(String key, Object value) {
        if (Objects.equals(committed.get(key), value) && committed.containsKey(key)) {
            pending.remove(key);
        } else {
            pending.put(key, value);
        }
    }

    /**
     * Liefert den Wert inklusive ungespeicherter Änderung.
     *
     * @param key Schlüssel
     * @return Formularwert
     */
    public Object get(String key) {
        return pending.containsKey(key) ? pending.get(key) : committed.get(key);
    }

    /**
     * Liefert den ausstehenden Diff-Patch.
     *
     * @return Patch der gesammelten Änderungen
     */
    public DiffPatch pendingPatch() {
        Map<String, Object> before = new LinkedHashMap<>();
        for (String key : pending.keySet()) {
            before.put(key, committed.get(key));
        }
        return new DiffPatch(before, pending);
    }

    /**
     * Wendet alle gesammelten Änderungen atomar an; Grafikänderungen starten den Bestätigungstimer.
     *
     * @param nowNanos aktuelle monotone Zeit in ns
     * @return angewendeter Patch
     */
    public DiffPatch apply(long nowNanos) {
        DiffPatch patch = pendingPatch();
        if (patch.isEmpty()) {
            return patch;
        }
        applier.accept(patch);
        boolean display = false;
        for (Map.Entry<String, Object> e : patch.after().entrySet()) {
            if (displayKeys.contains(e.getKey())) {
                display = true;
                if (!rollbackValues.containsKey(e.getKey())) {
                    rollbackValues.put(e.getKey(), patch.before().get(e.getKey()));
                }
            }
            committed.put(e.getKey(), e.getValue());
        }
        pending.clear();
        if (display) {
            confirmDeadline = nowNanos + CONFIRM_TIMEOUT_NANOS;
        }
        return patch;
    }

    /** Verwirft alle gesammelten, noch nicht angewendeten Änderungen. */
    public void discard() {
        pending.clear();
    }

    /**
     * Bestätigt einen ausstehenden Grafikwechsel.
     *
     * @return {@code true}, wenn eine Bestätigung ausstand
     */
    public boolean confirm() {
        boolean awaiting = !rollbackValues.isEmpty();
        rollbackValues.clear();
        return awaiting;
    }

    /**
     * Prüft den Bestätigungstimer; ab exakt {@link #CONFIRM_TIMEOUT_NANOS} nach dem Anwenden wird der
     * Vorzustand der Grafikschlüssel wiederhergestellt.
     *
     * @param nowNanos aktuelle monotone Zeit in ns
     * @return {@code true}, wenn in diesem Aufruf zurückgerollt wurde
     */
    public boolean update(long nowNanos) {
        if (rollbackValues.isEmpty() || nowNanos - confirmDeadline < 0) {
            return false;
        }
        Map<String, Object> current = new LinkedHashMap<>();
        for (String key : rollbackValues.keySet()) {
            current.put(key, committed.get(key));
        }
        DiffPatch revert = new DiffPatch(current, rollbackValues);
        applier.accept(revert);
        committed.putAll(rollbackValues);
        rollbackValues.clear();
        return true;
    }

    /**
     * Liefert die verbleibende Bestätigungszeit.
     *
     * @param nowNanos aktuelle monotone Zeit in ns
     * @return verbleibende ns (0 ohne ausstehende Bestätigung)
     */
    public long remainingNanos(long nowNanos) {
        return rollbackValues.isEmpty() ? 0L : Math.max(0L, confirmDeadline - nowNanos);
    }

    /**
     * Liefert den aktuellen Zustand der Transaktion.
     *
     * @return Phase
     */
    public Phase phase() {
        if (!rollbackValues.isEmpty()) {
            return Phase.AWAITING_CONFIRMATION;
        }
        return pending.isEmpty() ? Phase.CLEAN : Phase.EDITING;
    }

    /**
     * Liefert die aktuell gültigen (angewendeten) Einstellungen.
     *
     * @return unveränderliche Kopie
     */
    public Map<String, Object> committedValues() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(committed));
    }

    /**
     * Liefert die Grafikschlüssel mit Bestätigungspflicht.
     *
     * @return Schlüsselmenge
     */
    public Set<String> displayKeys() {
        return new LinkedHashSet<>(displayKeys);
    }
}
