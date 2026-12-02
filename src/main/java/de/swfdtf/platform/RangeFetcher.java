package de.swfdtf.platform;

import java.io.IOException;
import java.net.URI;

/**
 * Transport für Teilabrufe ({@code Range}-Requests) einer Ressource ({@code #5439}). Im Browser über die
 * Fetch-API, auf dem Desktop über {@link HttpRangeFetcher}, in Tests über Mocks.
 */
@FunctionalInterface
public interface RangeFetcher {

    /**
     * Antwort eines Teilabrufs.
     *
     * @param data        gelieferte Bytes
     * @param totalLength Gesamtlänge der Ressource laut {@code Content-Range}
     */
    record Part(byte[] data, long totalLength) {
    }

    /**
     * Lädt {@code length} Bytes ab {@code offset}.
     *
     * @param uri    Ressource
     * @param offset erstes Byte
     * @param length Anzahl Bytes (wird am Ende der Ressource gekürzt)
     * @return gelieferte Bytes und Gesamtlänge
     * @throws IOException bei Transportfehlern oder wenn der Server keine Range-Requests unterstützt
     */
    Part fetch(URI uri, long offset, long length) throws IOException;
}
