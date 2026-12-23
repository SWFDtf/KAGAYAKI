package de.swfdtf.tools;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Geräte-Inspektor für GPU-Informationen ({@code #5587}), der prüfbare Teil: Renderer, Treiberversion,
 * Extensions und Limits aus den Rohwerten einer GL-Abfrage. Die Abfrage selbst und die Studio-Anzeige sind nicht
 * enthalten; die Extension-Zeichenkette ist das Ergebnis von {@code glGetString(GL_EXTENSIONS)} bzw. der
 * Einzelabfragen mit {@code glGetStringi}.
 */
public final class GpuInfoInspector {

    private GpuInfoInspector() {
    }

    /**
     * Gesammelte GPU-Informationen eines Geräts.
     *
     * @param renderer   Renderer-Name
     * @param vendor     Hersteller
     * @param version    Treiberversion als Zeichenkette
     * @param extensions sortierte, eindeutige Extension-Namen
     * @param limits     benannte Limits mit ihrem Wert, sortiert nach Name
     */
    public record GpuInfo(String renderer, String vendor, String version, List<String> extensions,
            Map<String, Long> limits) {

        /**
         * Kompakter Konstruktor: kopiert Listen und Map unveränderlich.
         */
        public GpuInfo {
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(vendor, "vendor");
            Objects.requireNonNull(version, "version");
            extensions = List.copyOf(extensions);
            limits = Collections.unmodifiableSortedMap(new TreeMap<>(limits));
        }
    }

    /**
     * Baut die Inspektor-Sicht aus den Rohwerten. Leerraum trennt Extensions; doppelte Namen werden entfernt.
     *
     * @param renderer          Renderer-Name
     * @param vendor            Hersteller
     * @param version           Treiberversion
     * @param extensionsRaw     Extension-Zeichenkette, durch Leerraum getrennt; {@code null} gilt als leer
     * @param limits            benannte Limits
     * @return Inspektor-Sicht
     */
    public static GpuInfo parse(String renderer, String vendor, String version, String extensionsRaw,
            Map<String, Long> limits) {
        Objects.requireNonNull(limits, "limits");
        Set<String> extensions = new TreeSet<>();
        if (extensionsRaw != null) {
            for (String token : extensionsRaw.trim().split("\\s+")) {
                if (!token.isEmpty()) {
                    extensions.add(token);
                }
            }
        }
        return new GpuInfo(renderer, vendor, version, List.copyOf(extensions), limits);
    }

    /**
     * Textdarstellung für den Inspektor: Kopfzeilen, Limits und jede Extension in einer Zeile.
     *
     * @param info Inspektor-Sicht
     * @return mehrzeiliger Text
     */
    public static String render(GpuInfo info) {
        StringBuilder text = new StringBuilder();
        text.append("Renderer: ").append(info.renderer()).append('\n');
        text.append("Hersteller: ").append(info.vendor()).append('\n');
        text.append("Treiber: ").append(info.version()).append('\n');
        text.append("Extensions (").append(info.extensions().size()).append("):\n");
        for (String extension : info.extensions()) {
            text.append("  ").append(extension).append('\n');
        }
        text.append("Limits:\n");
        for (Map.Entry<String, Long> limit : info.limits().entrySet()) {
            text.append("  ").append(limit.getKey()).append(" = ").append(limit.getValue()).append('\n');
        }
        return text.toString();
    }
}
