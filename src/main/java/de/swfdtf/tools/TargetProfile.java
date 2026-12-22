package de.swfdtf.tools;

/**
 * Zielgerät der Geräteprofil-Bibliothek ({@code #5486}), Maße im Querformat in physischen Pixeln. Die Werte sind
 * gerundete Herstellerangaben bzw. Näherungen.
 *
 * @param id           Profil-ID
 * @param name         Anzeigename
 * @param category     {@code web}, {@code desktop}, {@code phone}, {@code tablet} oder {@code handheld}
 * @param platform     Plattformfamilie
 * @param width        Breite
 * @param height       Höhe
 * @param dpi          Pixeldichte
 * @param safeArea     Abstände des sicheren Bereichs vom Rand
 * @param gpuClass     {@code low}, {@code mid} oder {@code high}
 * @param textureLimit größte Texturkante in Pixeln
 * @param singleThread ob das Ziel nur einen Thread bietet
 */
public record TargetProfile(String id, String name, String category, String platform, int width, int height, int dpi,
                            SafeInsets safeArea, String gpuClass, int textureLimit, boolean singleThread) {

    /**
     * Abstände vom Bildschirmrand in Pixeln.
     *
     * @param left   links
     * @param top    oben
     * @param right  rechts
     * @param bottom unten
     */
    public record SafeInsets(int left, int top, int right, int bottom) {
    }
}
