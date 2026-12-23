package de.swfdtf.graphics;

/**
 * Auswahl des 2D-Lichtpfads ({@code #1602}). Ist Vulkan mit {@code VK_KHR_ray_query} verfügbar, wird der
 * Raytracing-Pfad gewählt. Auf allen anderen Systemen fällt die Auswahl auf den Radiance-Cascades-Pfad
 * ({@code RadianceCascadesGI}) zurück. Die Klasse prüft nur die Fähigkeiten. Einen Raytracing-Shader oder eine
 * Vulkan-Anbindung enthält sie nicht.
 */
public final class Rt2dLightPipeline {

    /** Gewählter Lichtpfad. */
    public enum LightPath {
        /** Hardware-Raytracing per {@code VK_KHR_ray_query}. */
        RAY_QUERY,
        /** Fallback auf den Radiance-Cascades-Pfad. */
        RADIANCE_CASCADES
    }

    /**
     * Fähigkeiten des laufenden Systems.
     *
     * @param vulkan true, wenn ein Vulkan-Gerät verfügbar ist
     * @param rayQueryExtension true, wenn {@code VK_KHR_ray_query} unterstützt wird
     */
    public record Capabilities(boolean vulkan, boolean rayQueryExtension) {
    }

    private final LightPath path;

    /**
     * Erstellt die Pipeline und wählt den Lichtpfad anhand der Fähigkeiten.
     *
     * @param capabilities erkannte Fähigkeiten, darf nicht null sein
     * @throws NullPointerException bei null
     */
    public Rt2dLightPipeline(Capabilities capabilities) {
        this.path = select(capabilities);
    }

    /**
     * Liefert den gewählten Lichtpfad.
     *
     * @return aktiver Pfad
     */
    public LightPath activePath() {
        return path;
    }

    /**
     * Wählt den Lichtpfad. Raytracing nur mit Vulkan und Ray-Query-Extension, sonst Radiance Cascades.
     *
     * @param capabilities erkannte Fähigkeiten, darf nicht null sein
     * @return gewählter Pfad
     * @throws NullPointerException bei null
     */
    public static LightPath select(Capabilities capabilities) {
        if (capabilities == null) {
            throw new NullPointerException("capabilities");
        }
        return capabilities.vulkan() && capabilities.rayQueryExtension()
                ? LightPath.RAY_QUERY
                : LightPath.RADIANCE_CASCADES;
    }
}
