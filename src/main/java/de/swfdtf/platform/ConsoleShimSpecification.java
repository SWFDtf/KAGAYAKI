package de.swfdtf.platform;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Entwurf einer offenen Schnittstellenspezifikation für Konsolen-Shims ({@code #5615}).
 *
 * <p>Ein Konsolen-Shim ist die Schicht, die ein Plattform-Port zwischen Engine und Konsolensystem stellt. Der Entwurf
 * beschreibt nur generische Ereignisse und Reaktionen aus {@link CertificationEvent}. Er enthält keine Details
 * proprietärer Konsolen-SDKs und keine Signaturschlüssel. Jedes Pflichtereignis braucht genau einen Callback, damit
 * die Zertifizierungs-Hooks vollständig verdrahtet sind.</p>
 */
public final class ConsoleShimSpecification {

    /**
     * Ein Eintrag des Entwurfs: Ereignis, Callback-Name des Shims und erwartete Engine-Reaktion.
     *
     * @param event          Pflichtereignis aus {@link CertificationEvent}
     * @param shimCallback   Name des Callbacks, den ein Shim bereitstellt (Kleinbuchstaben und Unterstrich)
     * @param engineReaction erwartete Reaktion der Engine auf das Ereignis
     */
    public record Hook(CertificationEvent event, String shimCallback, String engineReaction) {

        /**
         * Prüft die Felder.
         *
         * @throws NullPointerException     wenn ein Feld {@code null} ist
         * @throws IllegalArgumentException wenn der Callback-Name leer ist oder Großbuchstaben enthält
         */
        public Hook {
            Objects.requireNonNull(event, "event");
            Objects.requireNonNull(shimCallback, "shimCallback");
            Objects.requireNonNull(engineReaction, "engineReaction");
            if (shimCallback.isEmpty() || !shimCallback.equals(shimCallback.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Callback-Name muss nichtleer und kleingeschrieben sein");
            }
        }
    }

    private static final List<Hook> DRAFT = List.of(
            new Hook(CertificationEvent.USER_SWITCH, "on_user_switch",
                    "Speicherplätze des neuen Nutzers neu laden"),
            new Hook(CertificationEvent.STORAGE_NOTICE, "on_storage_notice",
                    "Speichern anbieten, bevor der Speicher voll ist"),
            new Hook(CertificationEvent.NETWORK_LOSS, "on_network_loss",
                    "Erfolge in die Warteschlange legen"),
            new Hook(CertificationEvent.SYSTEM_MENU_PAUSE, "on_system_menu_pause",
                    "Anwendung pausieren und Suspend bestätigen")
    );

    private ConsoleShimSpecification() {
    }

    /**
     * Liefert die Einträge des Entwurfs in fester Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public static List<Hook> draft() {
        return DRAFT;
    }

    /**
     * Liefert alle Pflichtereignisse, die der Entwurf nicht abdeckt.
     *
     * @return unveränderliche Menge; leer, wenn der Entwurf vollständig ist
     */
    public static Set<CertificationEvent> uncoveredEvents() {
        EnumSet<CertificationEvent> missing = EnumSet.allOf(CertificationEvent.class);
        for (Hook hook : DRAFT) {
            missing.remove(hook.event());
        }
        return Set.copyOf(missing);
    }
}
