package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Bündelt die Reaktionen auf Pflichtereignisse für Plattformanforderungen ({@code #5493}).
 *
 * <p>Jedes Ereignis kann mehrere Handler haben. {@link #uncovered()} zeigt Ereignisse ohne Handler, damit die
 * Checkliste bei fehlender Verdrahtung auffällt.</p>
 */
public final class CertificationHooks {

    private final EnumMap<CertificationEvent, List<Consumer<CertificationEvent>>> handlers =
            new EnumMap<>(CertificationEvent.class);

    /** Erzeugt eine Instanz ohne registrierte Handler. */
    public CertificationHooks() {
    }

    /**
     * Registriert einen Handler für ein Ereignis.
     *
     * @param event   Ereignis
     * @param handler Reaktion der Engine
     */
    public synchronized void on(CertificationEvent event, Consumer<CertificationEvent> handler) {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(handler, "handler");
        handlers.computeIfAbsent(event, ignored -> new ArrayList<>()).add(handler);
    }

    /**
     * Löst alle Handler eines Ereignisses aus.
     *
     * @param event Ereignis
     * @return Anzahl der aufgerufenen Handler
     */
    public int fire(CertificationEvent event) {
        Objects.requireNonNull(event, "event");
        List<Consumer<CertificationEvent>> snapshot;
        synchronized (this) {
            snapshot = List.copyOf(handlers.getOrDefault(event, List.of()));
        }
        for (Consumer<CertificationEvent> handler : snapshot) {
            handler.accept(event);
        }
        return snapshot.size();
    }

    /**
     * Liefert alle Ereignisse ohne registrierten Handler.
     *
     * @return unveränderliche Menge
     */
    public synchronized Set<CertificationEvent> uncovered() {
        EnumSet<CertificationEvent> missing = EnumSet.allOf(CertificationEvent.class);
        handlers.forEach((event, list) -> {
            if (!list.isEmpty()) {
                missing.remove(event);
            }
        });
        return Set.copyOf(missing);
    }
}
