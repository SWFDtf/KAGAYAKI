package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Register bekannter Geräteeigenheiten: aktiviert gezielte Umgehungen anhand der Modellkennung ({@code #5594}).
 *
 * <p>Ein Eintrag passt, wenn die Modellkennung die hinterlegte Teilzeichenkette enthält (Groß-/Kleinschreibung
 * egal). Jede aktive Umgehung wird mit Grund in die Log-Kategorie {@link #LOG_CATEGORY} geschrieben. Das
 * Register ist leer, bis ein Gerätefehler belegt ist.</p>
 */
public final class QuirkRegistry {

    /** Log-Kategorie für aktivierte Umgehungen. */
    public static final String LOG_CATEGORY = "Quirks";

    /**
     * Eintrag eines bekannten Gerätefehlers.
     *
     * @param modelContains Teilzeichenkette der Modellkennung
     * @param workaround    Kennung der Umgehung, z. B. {@code skip-async-upload}
     * @param reason        Grund für den Logeintrag
     */
    public record Quirk(String modelContains, String workaround, String reason) {

        /** Prüft, dass alle Felder gesetzt und die Muster nicht leer sind. */
        public Quirk {
            Objects.requireNonNull(modelContains, "modelContains");
            Objects.requireNonNull(workaround, "workaround");
            Objects.requireNonNull(reason, "reason");
            if (modelContains.isBlank() || workaround.isBlank()) {
                throw new IllegalArgumentException("Eintrag braucht Modellmuster und Umgehungskennung");
            }
        }
    }

    private final List<Quirk> quirks;

    /**
     * Erstellt das Register.
     *
     * @param quirks bekannte Gerätefehler in Prüfreihenfolge
     */
    public QuirkRegistry(List<Quirk> quirks) {
        this.quirks = List.copyOf(Objects.requireNonNull(quirks, "quirks"));
    }

    /**
     * Ermittelt die für ein Modell aktiven Umgehungen und protokolliert sie.
     *
     * @param modelId Modellkennung des Geräts, z. B. aus {@code hw.model}
     * @param logger  Logger für die Einträge
     * @return sortierte, unveränderliche Menge der aktiven Umgehungskennungen
     */
    public Set<String> activeWorkarounds(String modelId, EngineLogger logger) {
        Objects.requireNonNull(modelId, "modelId");
        Objects.requireNonNull(logger, "logger");
        String lower = modelId.toLowerCase(Locale.ROOT);
        Set<String> active = new TreeSet<>();
        for (Quirk quirk : quirks) {
            if (lower.contains(quirk.modelContains().toLowerCase(Locale.ROOT))) {
                active.add(quirk.workaround());
                logger.info(LOG_CATEGORY, "Geräte-Umgehung aktiv: " + quirk.workaround()
                        + " für Modell " + modelId + " (" + quirk.reason() + ")");
            }
        }
        return Collections.unmodifiableSet(active);
    }
}
