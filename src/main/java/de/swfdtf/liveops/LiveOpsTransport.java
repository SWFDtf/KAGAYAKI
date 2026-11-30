package de.swfdtf.liveops;

import java.io.IOException;

/**
 * SPI für den Netzwerkzugang der LiveOps-Dienste ({@code #5822}).
 *
 * <p>Implementierungen werden ausschließlich über {@link ConsentGatedTransport} angesprochen, damit kein Byte ohne
 * Zustimmung das Gerät verlässt.
 */
public interface LiveOpsTransport {

    /**
     * Sendet eine Anfrage und liefert die Antwort.
     *
     * @param request Anfrage
     * @return Antwort-Nutzdaten
     * @throws IOException bei Netzwerk- oder Serverfehlern
     */
    byte[] exchange(LiveOpsRequest request) throws IOException;
}
