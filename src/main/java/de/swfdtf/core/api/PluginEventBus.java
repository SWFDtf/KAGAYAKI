package de.swfdtf.core.api;

/**
 * Typisierter, vom Core vermittelter IPC-Ereignisbus zwischen isolierten Plugins ({@code #2848}).
 *
 * <p>Ereignisse sind Records aus Primitiven, Wrappern, {@link String}, Enums, {@link java.util.List}s und
 * verschachtelten Records. Der Bus serialisiert jedes Ereignis in einen neutralen Wertbaum (nur
 * {@code java.lang}/{@code java.util}) und rekonstruiert es pro Empfänger im Klassenlader des Empfängers; Plugins
 * referenzieren einander dadurch nie direkt. Plugins erhalten den Bus über
 * {@link PluginContext#service(Class)}.</p>
 */
public interface PluginEventBus {

    /**
     * Veröffentlicht ein Ereignis synchron an alle passenden {@link PluginEventListener}-Methoden.
     *
     * @param event Ereignis-Record
     * @return Anzahl erfolgreicher Zustellungen
     * @throws IllegalArgumentException wenn das Ereignis nicht serialisierbare Komponenten enthält
     */
    int publish(Record event);

    /**
     * Registriert alle {@link PluginEventListener}-Methoden eines Objekts.
     *
     * @param listener Objekt mit annotierten öffentlichen Methoden
     * @return Anzahl registrierter Methoden
     * @throws IllegalArgumentException wenn eine annotierte Methode ungültig ist
     */
    int subscribe(Object listener);

    /**
     * Entfernt alle Registrierungen eines Objekts.
     *
     * @param listener zuvor registriertes Objekt
     * @return Anzahl entfernter Methoden
     */
    int unsubscribe(Object listener);
}
