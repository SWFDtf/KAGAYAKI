package de.swfdtf.ai;

import java.io.IOException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Einzige Zugangsstelle zu {@link AiProvider}n mit Fähigkeitsabfrage und Freigabeprüfung ({@code #6022}).
 *
 * <p>Vor jedem Aufruf wird {@link AiProjectPolicy#permits(AiProvider)} geprüft; ein nicht freigegebener entfernter
 * Anbieter wird nie aufgerufen, so dass ohne Projektfreigabe kein externer Request entsteht. Wird über
 * {@link #configureCloudGuard(String, AiUsageLedger, TransmissionLog, Supplier)} eine Governance-Konfiguration
 * aktiviert, werden alle Cloud-Anbieter durch {@link CloudRequestGuard} umschlossen ({@code #6042}, {@code #6044}),
 * sodass Budgetprüfung, Trainingsnutzungs-Opt-out und Übertragungsprotokoll nicht umgangen werden können. Bei
 * automatischer Auswahl werden lokale Anbieter bevorzugt. Thread-sicher.</p>
 */
public final class AiProviderRegistry {

    private final Map<String, AiProvider> providers = new LinkedHashMap<>();
    private final Map<String, CloudRequestGuard.Approval> cloudApprovals = new LinkedHashMap<>();
    private volatile AiProjectPolicy policy;
    private String guardProjectId;
    private AiUsageLedger usageLedger;
    private TransmissionLog transmissionLog;
    private Supplier<YearMonth> monthSupplier;

    /**
     * Erzeugt eine Registry mit gegebener Projektfreigabe.
     *
     * @param policy Projektfreigabe
     */
    public AiProviderRegistry(AiProjectPolicy policy) {
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    /**
     * Erzeugt eine Registry mit Projektfreigabe und verpflichtendem {@link CloudRequestGuard} für alle
     * Cloud-Anbieter ({@code #6042}, {@code #6044}).
     *
     * @param policy          Projektfreigabe
     * @param projectId       Projektkennung für Budget und Übertragungsprotokoll
     * @param usageLedger     Budget- und Verbrauchsbuch
     * @param transmissionLog Übertragungsprotokoll
     * @param monthSupplier   liefert den aktuellen Abrechnungsmonat
     * @throws NullPointerException     wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn {@code projectId} leer ist
     */
    public AiProviderRegistry(AiProjectPolicy policy, String projectId, AiUsageLedger usageLedger,
                              TransmissionLog transmissionLog, Supplier<YearMonth> monthSupplier) {
        this(policy);
        configureCloudGuard(projectId, usageLedger, transmissionLog, monthSupplier);
    }

    /**
     * Aktiviert bzw. aktualisiert die verpflichtende Cloud-Steuerung ({@code #6042}, {@code #6044}).
     *
     * <p>Danach wird jeder entfernte Anbieter vor dem Zugriff automatisch mit {@link CloudRequestGuard}
     * umschlossen (auch über {@link #providersFor(AiCapability)}).</p>
     *
     * @param projectId       Projektkennung für Budget und Übertragungsprotokoll
     * @param usageLedger     Budget- und Verbrauchsbuch
     * @param transmissionLog Übertragungsprotokoll
     * @param monthSupplier   liefert den aktuellen Abrechnungsmonat
     * @throws NullPointerException     wenn ein Argument {@code null} ist
     * @throws IllegalArgumentException wenn {@code projectId} leer ist
     */
    public synchronized void configureCloudGuard(String projectId, AiUsageLedger usageLedger,
                                                 TransmissionLog transmissionLog,
                                                 Supplier<YearMonth> monthSupplier) {
        Objects.requireNonNull(projectId, "projectId");
        if (projectId.isBlank()) {
            throw new IllegalArgumentException("Projektkennung darf nicht leer sein");
        }
        this.guardProjectId = projectId;
        this.usageLedger = Objects.requireNonNull(usageLedger, "usageLedger");
        this.transmissionLog = Objects.requireNonNull(transmissionLog, "transmissionLog");
        this.monthSupplier = Objects.requireNonNull(monthSupplier, "monthSupplier");
    }

    /**
     * Hinterlegt die Cloud-Freigabe inklusive Angabe zur deaktivierten Trainingsnutzung für einen Anbieter
     * ({@code #6044}).
     *
     * @param approval Freigabe mit {@code trainingOptOut}-Kennzeichen
     * @throws NullPointerException wenn {@code approval} {@code null} ist
     */
    public synchronized void setCloudApproval(CloudRequestGuard.Approval approval) {
        Objects.requireNonNull(approval, "approval");
        cloudApprovals.put(approval.providerId(), approval);
    }

    /**
     * Liefert das konfigurierte Budget- und Verbrauchsbuch, sofern aktiviert.
     *
     * @return Verbrauchsbuch oder leer
     */
    public synchronized Optional<AiUsageLedger> usageLedger() {
        return Optional.ofNullable(usageLedger);
    }

    /**
     * Liefert das konfigurierte Übertragungsprotokoll, sofern aktiviert.
     *
     * @return Übertragungsprotokoll oder leer
     */
    public synchronized Optional<TransmissionLog> transmissionLog() {
        return Optional.ofNullable(transmissionLog);
    }

    /**
     * Registriert einen Anbieter.
     *
     * @param provider Anbieter
     * @throws IllegalArgumentException bei doppelter ID
     */
    public synchronized void register(AiProvider provider) {
        Objects.requireNonNull(provider, "provider");
        if (providers.putIfAbsent(provider.id(), provider) != null) {
            throw new IllegalArgumentException("Anbieter bereits registriert: " + provider.id());
        }
    }

    /**
     * Ersetzt die Projektfreigabe (z. B. nach Änderung der Projekteinstellungen).
     *
     * @param newPolicy neue Freigabe
     */
    public void setPolicy(AiProjectPolicy newPolicy) {
        this.policy = Objects.requireNonNull(newPolicy, "newPolicy");
    }

    /**
     * Aktuelle Projektfreigabe.
     *
     * @return Freigabe
     */
    public AiProjectPolicy policy() {
        return policy;
    }

    /**
     * Vereinigung der Fähigkeiten aller freigegebenen Anbieter.
     *
     * @return verfügbare Fähigkeiten
     */
    public synchronized Set<AiCapability> availableCapabilities() {
        Set<AiCapability> result = EnumSet.noneOf(AiCapability.class);
        for (AiProvider provider : providers.values()) {
            if (policy.permits(provider)) {
                result.addAll(provider.capabilities());
            }
        }
        return result;
    }

    /**
     * Freigegebene Anbieter einer Fähigkeit, lokale zuerst.
     *
     * <p>Bei aktivierter Cloud-Steuerung werden entfernte Anbieter bereits als {@link CloudRequestGuard}-Dekorator
     * zurückgegeben, sodass auch ein direkter Aufruf von {@link AiProvider#generate(AiRequest)} Budget,
     * Trainingsnutzungs-Opt-out und Übertragungsprotokoll durchläuft.</p>
     *
     * @param capability Fähigkeit
     * @return Anbieter
     */
    public synchronized List<AiProvider> providersFor(AiCapability capability) {
        List<AiProvider> local = new ArrayList<>();
        List<AiProvider> remote = new ArrayList<>();
        AiProjectPolicy current = policy;
        for (AiProvider provider : providers.values()) {
            if (provider.supports(capability) && current.permits(provider)) {
                (provider.remote() ? remote : local).add(wrapIfGuarded(provider));
            }
        }
        local.addAll(remote);
        return List.copyOf(local);
    }

    /**
     * Führt eine Anfrage beim ersten freigegebenen Anbieter mit passender Fähigkeit aus.
     *
     * @param request Anfrage
     * @return Antwort
     * @throws IOException bei Anbieterfehlern
     * @throws AiAccessDeniedException wenn kein freigegebener Anbieter die Fähigkeit bietet, die
     *         Trainingsnutzung nicht deaktiviert ist oder das Monatsbudget erschöpft ist
     */
    public AiResponse generate(AiRequest request) throws IOException {
        Objects.requireNonNull(request, "request");
        List<AiProvider> candidates = providersFor(request.capability());
        if (candidates.isEmpty()) {
            recordBlockedIfRemoteCandidate(request);
            throw new AiAccessDeniedException("Kein freigegebener KI-Anbieter für " + request.capability());
        }
        return candidates.get(0).generate(request);
    }

    /**
     * Führt eine Anfrage bei einem bestimmten Anbieter aus.
     *
     * @param providerId Anbieter-ID
     * @param request Anfrage
     * @return Antwort
     * @throws IOException bei Anbieterfehlern
     * @throws AiAccessDeniedException wenn der Anbieter unbekannt oder nicht freigegeben ist, die
     *         Trainingsnutzung nicht deaktiviert ist oder das Monatsbudget erschöpft ist
     * @throws IllegalArgumentException wenn der Anbieter die Fähigkeit nicht bietet
     */
    public AiResponse generate(String providerId, AiRequest request) throws IOException {
        Objects.requireNonNull(request, "request");
        AiProvider provider;
        AiProvider effective;
        TransmissionLog log;
        String project;
        synchronized (this) {
            provider = providers.get(providerId);
            effective = provider == null ? null : wrapIfGuarded(provider);
            log = transmissionLog;
            project = guardProjectId;
        }
        if (provider == null) {
            throw new AiAccessDeniedException("Unbekannter KI-Anbieter: " + providerId);
        }
        if (!policy.permits(provider)) {
            if (log != null && provider.remote()) {
                log.record(project, providerId, request.capability().name(), describeScope(request),
                        TransmissionLog.Outcome.BLOCKED_NOT_APPROVED);
            }
            throw new AiAccessDeniedException(
                    "Cloud-Anbieter '" + providerId + "' ist für dieses Projekt nicht freigegeben");
        }
        if (!provider.supports(request.capability())) {
            throw new IllegalArgumentException(providerId + " bietet " + request.capability() + " nicht an");
        }
        return effective.generate(request);
    }

    private AiProvider wrapIfGuarded(AiProvider provider) {
        if (usageLedger == null || !provider.remote() || provider instanceof CloudRequestGuard) {
            return provider;
        }
        CloudRequestGuard.Approval approval = cloudApprovals.getOrDefault(
                provider.id(), new CloudRequestGuard.Approval(provider.id(), false));
        return new CloudRequestGuard(provider, approval, guardProjectId, usageLedger, transmissionLog,
                monthSupplier);
    }

    private void recordBlockedIfRemoteCandidate(AiRequest request) {
        synchronized (this) {
            if (transmissionLog == null) {
                return;
            }
            for (AiProvider provider : providers.values()) {
                if (provider.remote() && provider.supports(request.capability()) && !policy.permits(provider)) {
                    transmissionLog.record(guardProjectId, provider.id(), request.capability().name(),
                            describeScope(request), TransmissionLog.Outcome.BLOCKED_NOT_APPROVED);
                }
            }
        }
    }

    private static String describeScope(AiRequest request) {
        Set<String> names = new TreeSet<>(request.parameters().keySet());
        String parameters = names.isEmpty() ? "keine" : String.join(", ", names);
        return "Eingabe " + request.input().length() + " Zeichen, Parameter: " + parameters;
    }
}
