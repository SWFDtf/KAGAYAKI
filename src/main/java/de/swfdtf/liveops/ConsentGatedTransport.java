package de.swfdtf.liveops;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Einwilligungs-Schranke vor jedem {@link LiveOpsTransport} ({@code #5822}).
 *
 * <p>Die Zustimmung wird bei <b>jeder</b> Anfrage unmittelbar vor dem Netzwerkzugriff geprüft; ohne aktive
 * Zustimmung zur Kategorie der Anfrage wird der Transport nicht aufgerufen und {@link Optional#empty()} geliefert.
 * Ein Widerruf wirkt dadurch ab der nächsten Anfrage.
 */
public final class ConsentGatedTransport {

    private final ConsentManager consent;
    private final LiveOpsTransport delegate;
    private final AtomicLong blocked = new AtomicLong();
    private final AtomicLong forwarded = new AtomicLong();

    /**
     * Erzeugt die Schranke.
     *
     * @param consent Einwilligungsverwaltung
     * @param delegate eigentlicher Transport
     */
    public ConsentGatedTransport(ConsentManager consent, LiveOpsTransport delegate) {
        this.consent = Objects.requireNonNull(consent, "consent");
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * Leitet die Anfrage nur bei aktiver Zustimmung weiter.
     *
     * @param request Anfrage
     * @return Antwort oder leer, wenn die Zustimmung fehlt
     * @throws IOException bei Transportfehlern
     */
    public Optional<byte[]> exchange(LiveOpsRequest request) throws IOException {
        if (!consent.isGranted(request.category())) {
            blocked.incrementAndGet();
            return Optional.empty();
        }
        forwarded.incrementAndGet();
        return Optional.of(delegate.exchange(request));
    }

    /**
     * Wegen fehlender Zustimmung blockierte Anfragen.
     *
     * @return Anzahl
     */
    public long blockedRequests() {
        return blocked.get();
    }

    /**
     * An den Transport weitergeleitete Anfragen.
     *
     * @return Anzahl
     */
    public long forwardedRequests() {
        return forwarded.get();
    }
}
