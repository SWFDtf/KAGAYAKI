package de.swfdtf.ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Einzige Zugangsstelle zu {@link AiProvider}n mit Fähigkeitsabfrage und Freigabeprüfung ({@code #6022}).
 *
 * <p>Vor jedem Aufruf wird {@link AiProjectPolicy#permits(AiProvider)} geprüft; ein nicht freigegebener entfernter
 * Anbieter wird nie aufgerufen, so dass ohne Projektfreigabe kein externer Request entsteht. Bei automatischer
 * Auswahl werden lokale Anbieter bevorzugt. Thread-sicher.</p>
 */
public final class AiProviderRegistry {

    private final Map<String, AiProvider> providers = new LinkedHashMap<>();
    private volatile AiProjectPolicy policy;

    /**
     * Erzeugt eine Registry mit gegebener Projektfreigabe.
     *
     * @param policy Projektfreigabe
     */
    public AiProviderRegistry(AiProjectPolicy policy) {
        this.policy = Objects.requireNonNull(policy, "policy");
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
     * @param capability Fähigkeit
     * @return Anbieter
     */
    public synchronized List<AiProvider> providersFor(AiCapability capability) {
        List<AiProvider> local = new ArrayList<>();
        List<AiProvider> remote = new ArrayList<>();
        AiProjectPolicy current = policy;
        for (AiProvider provider : providers.values()) {
            if (provider.supports(capability) && current.permits(provider)) {
                (provider.remote() ? remote : local).add(provider);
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
     * @throws AiAccessDeniedException wenn kein freigegebener Anbieter die Fähigkeit bietet
     */
    public AiResponse generate(AiRequest request) throws IOException {
        List<AiProvider> candidates = providersFor(request.capability());
        if (candidates.isEmpty()) {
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
     * @throws AiAccessDeniedException wenn der Anbieter unbekannt oder nicht freigegeben ist
     * @throws IllegalArgumentException wenn der Anbieter die Fähigkeit nicht bietet
     */
    public AiResponse generate(String providerId, AiRequest request) throws IOException {
        AiProvider provider;
        synchronized (this) {
            provider = providers.get(providerId);
        }
        if (provider == null) {
            throw new AiAccessDeniedException("Unbekannter KI-Anbieter: " + providerId);
        }
        if (!policy.permits(provider)) {
            throw new AiAccessDeniedException(
                    "Cloud-Anbieter '" + providerId + "' ist für dieses Projekt nicht freigegeben");
        }
        if (!provider.supports(request.capability())) {
            throw new IllegalArgumentException(providerId + " bietet " + request.capability() + " nicht an");
        }
        return provider.generate(request);
    }
}
