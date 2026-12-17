package de.swfdtf.ai;

import java.io.IOException;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Dekorator um einen Cloud-Anbieter, der Projektdaten nur mit Freigabe und deaktivierter Trainingsnutzung sendet,
 * das Monatsbudget prüft und jede Übertragung protokolliert ({@code #6042}, {@code #6044}).
 *
 * <p>Lokale Anbieter ({@link AiProvider#remote()} {@code == false}) werden unverändert durchgereicht und nicht
 * protokolliert. Für Cloud-Anbieter gilt: Die Freigabe muss genau diesen Anbieter nennen und die Trainingsnutzung
 * deaktivieren; danach wird das Budget geprüft. Jede Anfrage, auch eine blockierte, erzeugt einen Protokolleintrag.</p>
 */
public final class CloudRequestGuard implements AiProvider {

    /**
     * Freigabe eines Cloud-Anbieters für das Projekt.
     *
     * @param providerId     freigegebener Anbieter
     * @param trainingOptOut {@code true}, wenn der Anbieter die Nutzung der Daten zum Training deaktiviert hat
     */
    public record Approval(String providerId, boolean trainingOptOut) {

        /**
         * Prüft die Freigabe.
         *
         * @param providerId     Anbieterkennung, darf nicht {@code null} sein
         * @param trainingOptOut Trainingsnutzung deaktiviert
         * @throws NullPointerException wenn {@code providerId} {@code null} ist
         */
        public Approval {
            Objects.requireNonNull(providerId, "providerId");
        }
    }

    /** Schätzung der Tokens je Zeichen-Block, identisch mit {@link ContextAssembler#estimateTokens(String)}. */
    private static final int BYTES_PER_TOKEN = 4;

    private final AiProvider delegate;
    private final Approval approval;
    private final String projectId;
    private final AiUsageLedger ledger;
    private final TransmissionLog log;
    private final Supplier<YearMonth> month;

    /**
     * Legt den Dekorator an.
     *
     * @param delegate  umschlossener Anbieter
     * @param approval  Freigabe des Projekts
     * @param projectId Projektkennung
     * @param ledger    Budget- und Verbrauchsbuch
     * @param log       Übertragungsprotokoll
     * @param month     liefert den aktuellen Abrechnungsmonat
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public CloudRequestGuard(AiProvider delegate, Approval approval, String projectId, AiUsageLedger ledger,
                             TransmissionLog log, Supplier<YearMonth> month) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.approval = Objects.requireNonNull(approval, "approval");
        this.projectId = Objects.requireNonNull(projectId, "projectId");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.log = Objects.requireNonNull(log, "log");
        this.month = Objects.requireNonNull(month, "month");
    }

    /**
     * Liefert die Kennung des umschlossenen Anbieters.
     *
     * @return Anbieterkennung
     */
    @Override
    public String id() {
        return delegate.id();
    }

    /**
     * Gibt an, ob der umschlossene Anbieter ein Cloud-Anbieter ist.
     *
     * @return der Wert des umschlossenen Anbieters
     */
    @Override
    public boolean remote() {
        return delegate.remote();
    }

    /**
     * Liefert die Fähigkeiten des umschlossenen Anbieters.
     *
     * @return unveränderliche Fähigkeitsmenge des Anbieters
     */
    @Override
    public Set<AiCapability> capabilities() {
        return delegate.capabilities();
    }

    /**
     * Fragt die Fähigkeit beim umschlossenen Anbieter ab.
     *
     * @param capability angefragte Fähigkeit
     * @return {@code true}, wenn der Anbieter die Fähigkeit unterstützt
     */
    @Override
    public boolean supports(AiCapability capability) {
        return delegate.supports(capability);
    }

    /**
     * Sendet die Anfrage, sofern der Anbieter ein Cloud-Anbieter ist, freigegeben und das Budget ausreichend ist.
     *
     * @param request Anfrage
     * @return Antwort des umschlossenen Anbieters
     * @throws AiAccessDeniedException wenn die Anfrage nicht freigegeben oder das Budget erschöpft ist
     * @throws IOException             wenn der Anbieter die Anfrage nicht beantworten kann
     */
    @Override
    public AiResponse generate(AiRequest request) throws IOException {
        Objects.requireNonNull(request, "request");
        if (!delegate.remote()) {
            return delegate.generate(request);
        }
        YearMonth currentMonth = month.get();
        String capability = request.capability().name();
        String scope = dataScope(request);
        long estimated = tokens(request.input().length());
        if (!approval.providerId().equals(delegate.id()) || !approval.trainingOptOut()) {
            log.record(projectId, id(), capability, scope, TransmissionLog.Outcome.BLOCKED_NOT_APPROVED);
            throw new AiAccessDeniedException("Anbieter " + id() + " ist für Projekt " + projectId
                    + " nicht freigegeben oder nutzt Trainingsdaten: Projektdaten werden nicht gesendet.");
        }
        try {
            ledger.requireCapacity(projectId, currentMonth, estimated);
        } catch (AiAccessDeniedException blocked) {
            log.record(projectId, id(), capability, scope, TransmissionLog.Outcome.BLOCKED_BUDGET);
            throw blocked;
        }
        String function = request.parameters().getOrDefault("function", capability);
        AiResponse response;
        try {
            response = delegate.generate(request);
        } catch (IOException | RuntimeException failure) {
            ledger.record(projectId, currentMonth, function, estimated);
            log.record(projectId, id(), capability, scope, TransmissionLog.Outcome.FAILED);
            throw failure;
        }
        ledger.record(projectId, currentMonth, function, estimated + tokens(response.data().length));
        log.record(projectId, id(), capability, scope, TransmissionLog.Outcome.SENT);
        return response;
    }

    private static String dataScope(AiRequest request) {
        Set<String> names = new TreeSet<>(request.parameters().keySet());
        String parameters = names.isEmpty() ? "keine" : String.join(", ", names);
        return "Eingabe " + request.input().length() + " Zeichen, Parameter: " + parameters;
    }

    private static long tokens(long bytesOrChars) {
        return (bytesOrChars + BYTES_PER_TOKEN - 1) / BYTES_PER_TOKEN;
    }
}
