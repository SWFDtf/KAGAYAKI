package de.swfdtf.state;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Synchroner, typisierter Ereignis-Bus für {@link QuestEvent}s ({@code #4043}). Abonnenten werden exakt nach
 * Ereignistyp indiziert; {@link #publish(QuestEvent)} ruft nur die passenden Abonnenten in Registrierungsreihenfolge
 * auf. Verschachteltes Veröffentlichen aus einem Abonnenten heraus wird sofort zugestellt. Lebt bewusst in
 * {@code state}, da das Paket nicht von {@code core} abhängen darf; ein Adapter kann Engine-Ereignisse hierher
 * weiterreichen.
 */
public final class QuestEventBus {

    private final Map<Class<? extends QuestEvent>, List<Consumer<? super QuestEvent>>> listeners =
            new ConcurrentHashMap<>();

    /** Erzeugt einen Bus ohne Abonnenten. */
    public QuestEventBus() {
    }

    /**
     * Abonniert einen Ereignistyp.
     *
     * @param type     exakter Ereignistyp
     * @param listener Abonnent
     * @param <T>      Ereignistyp
     * @return Handle, dessen {@link Runnable#run()} das Abonnement beendet
     */
    public <T extends QuestEvent> Runnable subscribe(Class<T> type, Consumer<? super T> listener) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(listener, "listener");
        Consumer<? super QuestEvent> adapter = e -> listener.accept(type.cast(e));
        List<Consumer<? super QuestEvent>> list = listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>());
        list.add(adapter);
        return () -> list.remove(adapter);
    }

    /**
     * Stellt ein Ereignis synchron allen Abonnenten seines Typs zu.
     *
     * @param event Ereignis
     */
    public void publish(QuestEvent event) {
        Objects.requireNonNull(event, "event");
        List<Consumer<? super QuestEvent>> list = listeners.get(event.getClass());
        if (list != null) {
            for (Consumer<? super QuestEvent> l : list) {
                l.accept(event);
            }
        }
    }

    /**
     * Liefert die Zahl der Abonnenten eines Typs.
     *
     * @param type Ereignistyp
     * @return Anzahl
     */
    public int listenerCount(Class<? extends QuestEvent> type) {
        List<Consumer<? super QuestEvent>> list = listeners.get(type);
        return list == null ? 0 : list.size();
    }
}
