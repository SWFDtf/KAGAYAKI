package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Sperrliste fehlerhafter GPU-/Treiberkombinationen ({@code #5527}).
 *
 * <p>Ein Eintrag passt, wenn Hersteller und Renderer-Name die jeweils angegebene Teilzeichenkette enthalten
 * (Groß-/Kleinschreibung egal). Passt ein Eintrag und wurde Vulkan angefordert, wird auf GLES ausgewichen und
 * ein Logeintrag mit dem Grund geschrieben. Die Liste ist leer, bis ein Treiberfehler belegt ist.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt eine gemeldete Treiberkennung auf dem Zielsystem. Diese Klasse
 * prüft die Entscheidung gegen gemeldete (auch simulierte) Treiberdaten, nicht gegen echte Treiber.</p>
 */
public final class GpuDriverBlocklist {

    /** Log-Kategorie für Sperrlisten-Entscheidungen. */
    public static final String LOG_CATEGORY = "Renderer";

    /**
     * Gemeldete Treiberdaten.
     *
     * @param vendor   Herstellername
     * @param renderer Renderer-Bezeichnung
     * @param version  Treiberversion
     */
    public record DriverInfo(String vendor, String renderer, String version) {

        /** Prüft, dass keine Feldwerte {@code null} sind. */
        public DriverInfo {
            Objects.requireNonNull(vendor, "vendor");
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(version, "version");
        }
    }

    /**
     * Sperreintrag für eine fehlerhafte Kombination.
     *
     * @param vendorContains   Teilzeichenkette des Herstellers
     * @param rendererContains Teilzeichenkette des Renderers
     * @param reason           Grund für den Logeintrag
     */
    public record Entry(String vendorContains, String rendererContains, String reason) {

        /** Prüft, dass alle Felder gesetzt und die Muster nicht leer sind. */
        public Entry {
            Objects.requireNonNull(vendorContains, "vendorContains");
            Objects.requireNonNull(rendererContains, "rendererContains");
            Objects.requireNonNull(reason, "reason");
            if (vendorContains.isBlank() || rendererContains.isBlank()) {
                throw new IllegalArgumentException("Sperreintrag braucht Hersteller- und Renderer-Muster");
            }
        }

        /**
         * Prüft, ob der Eintrag zu den Treiberdaten passt.
         *
         * @param info Treiberdaten
         * @return {@code true} bei Übereinstimmung
         */
        boolean matches(DriverInfo info) {
            return info.vendor().toLowerCase(Locale.ROOT).contains(vendorContains.toLowerCase(Locale.ROOT))
                    && info.renderer().toLowerCase(Locale.ROOT).contains(rendererContains.toLowerCase(Locale.ROOT));
        }
    }

    /** Grafik-API, auf die die Sperrliste entscheidet. */
    public enum Api {
        /** Vulkan 1.3. */
        VULKAN,
        /** OpenGL ES 3 als Rückfall für Vulkan. */
        GLES,
        /** OpenGL 3.3 Core. */
        GL
    }

    /**
     * Ergebnis der Prüfung.
     *
     * @param api      tatsächlich zu verwendende Grafik-API
     * @param fellBack {@code true}, wenn statt Vulkan auf GLES ausgewichen wurde
     * @param reason   Grund bei Rückfall (sonst leer)
     */
    public record Decision(Api api, boolean fellBack, String reason) {

        /** Prüft, dass die API gesetzt ist; ein fehlender Grund wird leer. */
        public Decision {
            Objects.requireNonNull(api, "api");
            reason = Objects.requireNonNullElse(reason, "");
        }
    }

    private final List<Entry> entries;

    /**
     * Erzeugt eine Sperrliste.
     *
     * @param entries Einträge, kopiert
     */
    public GpuDriverBlocklist(List<Entry> entries) {
        this.entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }

    /**
     * Liefert eine leere Sperrliste.
     *
     * @return Liste ohne Einträge
     */
    public static GpuDriverBlocklist empty() {
        return new GpuDriverBlocklist(List.of());
    }

    /**
     * Prüft die angeforderte API gegen die Sperrliste.
     *
     * <p>Vulkan wird bei einem passenden Eintrag durch GLES ersetzt und der Grund protokolliert. GL und GLES
     * bleiben unverändert.</p>
     *
     * @param info      gemeldete Treiberdaten
     * @param requested angeforderte API
     * @param logger    Logger für den Rückfall, darf {@code null} sein
     * @return Entscheidung
     */
    public Decision resolve(DriverInfo info, Api requested, EngineLogger logger) {
        Objects.requireNonNull(info, "info");
        Objects.requireNonNull(requested, "requested");
        if (requested != Api.VULKAN) {
            return new Decision(requested, false, "");
        }
        for (Entry entry : entries) {
            if (entry.matches(info)) {
                String message = "Vulkan gesperrt für " + info.vendor() + " / " + info.renderer()
                        + " (Treiber " + info.version() + "): " + entry.reason() + " — Rückfall auf GLES";
                if (logger != null) {
                    logger.warn(LOG_CATEGORY, message);
                }
                return new Decision(Api.GLES, true, message);
            }
        }
        return new Decision(requested, false, "");
    }
}
