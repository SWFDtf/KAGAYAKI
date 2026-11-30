package de.swfdtf.ai;

import java.util.Objects;
import java.util.Set;

/**
 * Projektfreigabe für KI-Anbieter ({@code #6022}): Cloud-Anbieter sind standardmäßig gesperrt und nur aktiv, wenn
 * das Projekt Cloud-Nutzung ausdrücklich erlaubt <em>und</em> den Anbieter namentlich freigibt.
 *
 * @param cloudAllowed ausdrückliche Projektfreigabe für entfernte Anbieter
 * @param allowedRemoteProviders namentlich freigegebene entfernte Anbieter-IDs
 */
public record AiProjectPolicy(boolean cloudAllowed, Set<String> allowedRemoteProviders) {

    /** Standard: nur lokale Anbieter. */
    public static final AiProjectPolicy LOCAL_ONLY = new AiProjectPolicy(false, Set.of());

    /**
     * Prüft und kopiert die Komponenten.
     *
     * @param cloudAllowed ausdrückliche Projektfreigabe
     * @param allowedRemoteProviders freigegebene entfernte Anbieter-IDs
     */
    public AiProjectPolicy {
        allowedRemoteProviders = Set.copyOf(Objects.requireNonNull(allowedRemoteProviders, "allowedRemoteProviders"));
    }

    /**
     * Erzeugt eine Freigabe für die genannten Cloud-Anbieter.
     *
     * @param providerIds freigegebene Anbieter-IDs
     * @return Richtlinie
     */
    public static AiProjectPolicy allowCloud(String... providerIds) {
        return new AiProjectPolicy(true, Set.of(providerIds));
    }

    /**
     * Prüft, ob ein Anbieter benutzt werden darf.
     *
     * @param provider Anbieter
     * @return {@code true} für lokale oder ausdrücklich freigegebene entfernte Anbieter
     */
    public boolean permits(AiProvider provider) {
        return !provider.remote() || (cloudAllowed && allowedRemoteProviders.contains(provider.id()));
    }
}
