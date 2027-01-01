package de.swfdtf.state;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Rollback-sicherer Filter für Audio- und VFX-Ereignisse ({@code #5060}): verhindert, dass während einer
 * Rollback-Resimulation bereits ausgelöste Sounds oder Effekte doppelt abgespielt werden, und storniert
 * vorhergesagte Ereignisse sauber über den {@link Listener}, wenn sie nach einem Rollback im korrigierten Verlauf
 * nicht mehr auftreten.
 *
 * <p>Bestätigte Ticks werden über {@link #confirmThrough(long)} aus dem aktiven Fenster entfernt, sodass der
 * Speicherbedarf dauerhaft begrenzt bleibt. Nicht thread-sicher.</p>
 */
public final class RollbackEventFilter {

    /**
     * Art eines rollback-gefilterten Ereignisses.
     */
    public enum Kind {
        /** Akustisches Ereignis (Sound-Effekt, Trefferklang). */
        AUDIO,
        /** Visuelles Effekt-Ereignis (Partikel, Hit-Spark, Screen-Flash). */
        VFX
    }

    /**
     * Eindeutiger Schlüssel eines Ereignisses an einem Simulations-Tick.
     *
     * @param tick     Simulations-Tick der Auslösung
     * @param kind     Art des Ereignisses (Audio oder VFX)
     * @param eventId  fachliche Kennung (z. B. {@code "hit_sound"})
     * @param entityId zugehörige Entitäts-ID
     */
    public record EventKey(long tick, Kind kind, String eventId, int entityId) {

        /**
         * Validiert Nicht-Null der Pflichtfelder.
         */
        public EventKey {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(eventId, "eventId");
        }
    }

    /**
     * Empfänger für tatsächlich auszulösende bzw. zu stornierende Audio- und VFX-Ereignisse.
     */
    public interface Listener {

        /**
         * Löst ein Ereignis erstmals aus und gibt einen eindeutigen Handle (z. B. Voice- oder Effekt-ID) zurück.
         *
         * @param key Ereignisschlüssel
         * @return Handle für eine eventuelle spätere Stornierung
         */
        long onTrigger(EventKey key);

        /**
         * Storniert ein zuvor vorhergesagtes Ereignis, das im korrigierten Verlauf nach einem Rollback entfällt.
         *
         * @param key    Ereignisschlüssel
         * @param handle Handle aus {@link #onTrigger(EventKey)}
         */
        void onCancel(EventKey key, long handle);
    }

    private final Listener listener;
    private final Map<EventKey, Long> activeHandles = new LinkedHashMap<>();
    private final Set<EventKey> seenInResimulation = new HashSet<>();
    private boolean resimulating;
    private long rollbackTargetTick;
    private long triggeredCount;
    private long suppressedDuplicates;
    private long cancelledCount;

    /**
     * Erzeugt einen Ereignisfilter mit dem angegebenen {@link Listener}.
     *
     * @param listener Auslöse- und Stornierungsempfänger
     */
    public RollbackEventFilter(Listener listener) {
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Beginnt eine Rollback-Resimulation ab {@code targetTick}. Alle bereits aktiven Ereignisse ab diesem Tick
     * werden bis {@link #endRollback(long)} auf Wiederauftreten geprüft.
     *
     * @param targetTick erster resimulierter Tick
     * @throws IllegalStateException wenn bereits eine Resimulation aktiv ist
     */
    public void beginRollback(long targetTick) {
        if (resimulating) {
            throw new IllegalStateException("Rollback-Resimulation bereits aktiv");
        }
        resimulating = true;
        rollbackTargetTick = targetTick;
        seenInResimulation.clear();
    }

    /**
     * Meldet ein Ereignis während normaler Simulation oder Resimulation. Wurde dasselbe Ereignis am selben Tick
     * bereits ausgelöst, wird es unterdrückt.
     *
     * @param tick     Simulations-Tick
     * @param kind     Audio oder VFX
     * @param eventId  Ereignis-ID
     * @param entityId Entitäts-ID
     * @return {@code true}, wenn das Ereignis neu ausgelöst wurde; {@code false}, wenn es als Duplikat unterdrückt
     *         wurde
     */
    public boolean emit(long tick, Kind kind, String eventId, int entityId) {
        EventKey key = new EventKey(tick, kind, eventId, entityId);
        if (activeHandles.containsKey(key)) {
            if (resimulating && tick >= rollbackTargetTick) {
                seenInResimulation.add(key);
            }
            suppressedDuplicates++;
            return false;
        }
        long handle = listener.onTrigger(key);
        activeHandles.put(key, handle);
        if (resimulating && tick >= rollbackTargetTick) {
            seenInResimulation.add(key);
        }
        triggeredCount++;
        return true;
    }

    /**
     * Beendet eine Rollback-Resimulation bis einschließlich {@code currentTick}. Alle zuvor ausgelösten Ereignisse
     * im Bereich {@code [rollbackTargetTick, currentTick]} (sowie darüber hinaus), die während der Resimulation nicht
     * erneut auftraten, werden über {@link Listener#onCancel(EventKey, long)} storniert.
     *
     * @param currentTick aktueller Tick am Ende der Resimulation
     * @return Anzahl stornierter Ereignisse
     * @throws IllegalStateException wenn keine Resimulation aktiv ist
     */
    public int endRollback(long currentTick) {
        if (!resimulating) {
            throw new IllegalStateException("Keine aktive Rollback-Resimulation");
        }
        int cancelled = 0;
        Iterator<Map.Entry<EventKey, Long>> it = activeHandles.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<EventKey, Long> entry = it.next();
            EventKey key = entry.getKey();
            if (key.tick() >= rollbackTargetTick && !seenInResimulation.contains(key)) {
                it.remove();
                listener.onCancel(key, entry.getValue());
                cancelledCount++;
                cancelled++;
            }
        }
        resimulating = false;
        seenInResimulation.clear();
        return cancelled;
    }

    /**
     * Entfernt bestätigte Ereignisse bis einschließlich {@code confirmedTick} aus dem aktiven Verfolgungsfenster.
     *
     * @param confirmedTick höchster endgültig bestätigter Tick
     * @return Anzahl bereinigter Einträge
     */
    public int confirmThrough(long confirmedTick) {
        int pruned = 0;
        Iterator<Map.Entry<EventKey, Long>> it = activeHandles.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getKey().tick() <= confirmedTick) {
                it.remove();
                pruned++;
            }
        }
        return pruned;
    }

    /**
     * Prüft, ob ein Ereignisschlüssel aktuell im unbestätigten Fenster aktiv ist.
     *
     * @param key Ereignisschlüssel
     * @return {@code true}, wenn aktiv
     */
    public boolean isActive(EventKey key) {
        return activeHandles.containsKey(key);
    }

    /**
     * Gibt an, ob gerade eine Rollback-Resimulation läuft.
     *
     * @return {@code true} während einer Resimulation
     */
    public boolean isResimulating() {
        return resimulating;
    }

    /**
     * Anzahl aktuell im Fenster gehaltener Ereignisse.
     *
     * @return Anzahl
     */
    public int activeCount() {
        return activeHandles.size();
    }

    /**
     * Gesamtzahl tatsächlich ausgelöster Ereignisse.
     *
     * @return Auslösezähler
     */
    public long triggeredCount() {
        return triggeredCount;
    }

    /**
     * Gesamtzahl unterdrückter Duplikate bei Resimulation.
     *
     * @return Duplikatzähler
     */
    public long suppressedDuplicates() {
        return suppressedDuplicates;
    }

    /**
     * Gesamtzahl stornierter fehlvorhergesagter Ereignisse.
     *
     * @return Stornierungszähler
     */
    public long cancelledCount() {
        return cancelledCount;
    }
}
