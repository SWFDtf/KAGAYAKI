package de.swfdtf.platform;

import java.io.IOException;
import java.util.List;

/**
 * Minimale transaktionale Key-Value-Schnittstelle nach dem Vorbild von IndexedDB ({@code #5438}). Im Browser über
 * die IndexedDB-API implementiert (Object-Stores, {@code readwrite}-Transaktionen), in Tests über
 * {@link InMemoryIndexedDbBackend}.
 */
public interface IndexedDbBackend {

    /**
     * Geschätzte Speichernutzung ({@code navigator.storage.estimate()}).
     *
     * @param usage belegte Bytes
     * @param quota verfügbare Bytes insgesamt
     */
    record StorageEstimate(long usage, long quota) {
    }

    /** Eine Lese-/Schreibtransaktion; ohne {@link #commit()} wird beim Schließen verworfen. */
    interface Transaction extends AutoCloseable {

        /**
         * Liest einen Wert.
         *
         * @param store Object-Store
         * @param key   Schlüssel
         * @return Wert oder {@code null}
         * @throws IOException bei Backend-Fehlern
         */
        byte[] get(String store, String key) throws IOException;

        /**
         * Schreibt einen Wert (wirksam erst mit {@link #commit()}).
         *
         * @param store Object-Store
         * @param key   Schlüssel
         * @param value Wert
         * @throws IOException bei Backend-Fehlern
         */
        void put(String store, String key, byte[] value) throws IOException;

        /**
         * Löscht einen Wert (wirksam erst mit {@link #commit()}).
         *
         * @param store Object-Store
         * @param key   Schlüssel
         * @throws IOException bei Backend-Fehlern
         */
        void delete(String store, String key) throws IOException;

        /**
         * Alle Schlüssel eines Stores.
         *
         * @param store Object-Store
         * @return Schlüssel
         * @throws IOException bei Backend-Fehlern
         */
        List<String> keys(String store) throws IOException;

        /**
         * Übernimmt alle Änderungen atomar.
         *
         * @throws QuotaExceededException wenn der Speicher nicht reicht (nichts wird übernommen)
         * @throws IOException            bei sonstigen Fehlern
         */
        void commit() throws IOException;

        @Override
        void close() throws IOException;
    }

    /**
     * Beginnt eine Transaktion.
     *
     * @return Transaktion
     * @throws IOException bei Backend-Fehlern
     */
    Transaction begin() throws IOException;

    /**
     * Fragt Nutzung und Quota ab.
     *
     * @return Schätzung
     * @throws IOException bei Backend-Fehlern
     */
    StorageEstimate estimate() throws IOException;
}
