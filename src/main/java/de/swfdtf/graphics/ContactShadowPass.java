package de.swfdtf.graphics;

/**
 * Screen-Space Contact Shadows per Micro-Raymarch ({@code #1651}) für 2.5D-Figuren und Requisiten.
 *
 * <p>Je Pixel verfolgt der Pass {@value #STEPS} kurze Schritte im linearen Tiefenpuffer in Richtung des
 * Hauptlichts. Ein Schritt zählt als verdeckt, wenn der Puffer an der Schrittposition nähere Geometrie enthält als der
 * Strahl (Differenz größer als {@code bias} und kleiner als {@code thickness}, damit weit entfernte Vordergründe
 * nicht den Hintergrund verdunkeln). Die Sichtbarkeit ist {@code 1 − strength · Treffer / 8}. Weil die Strahlen nur
 * wenige Zentimeter lang sind, werden Details unterhalb der Texelgröße einer Shadow-Map am Bodenkontakt sichtbar
 * verdunkelt.</p>
 *
 * <p>Konvention: Der Puffer ist ein {@code float}-Array mit linearer, positiver Betrachtertiefe (je Zeile von links
 * nach rechts). Die Lichtrichtung {@code (dirX, dirY, dirDepth)} ist ein Einheitsvektor in Weltmaßstab: {@code dirX}
 * und {@code dirY} zeigen entlang wachsender Spalten- bzw. Zeilenindizes, {@code dirDepth} ist die Tiefenänderung
 * (negativ = zur Kamera hin). Weltlängen werden mit {@code pixelsPerUnit} in Pixel umgerechnet (orthografische
 * beziehungsweise Nahbereichs-Näherung, passend für 2.5D-Szenen).</p>
 */
public final class ContactShadowPass {

    /** Anzahl der Raymarch-Schritte je Pixel. */
    public static final int STEPS = 8;

    /**
     * GLSL-Fragment-Shader (330 core): liest {@code uDepth} (linear, {@code R32F}) per {@code texelFetch} und schreibt
     * die Sichtbarkeit nach {@code .r}. Entspricht {@link #visibility} bis auf die Float-Genauigkeit.
     */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uDepth;
            uniform vec3 uDir;
            uniform float uRayLength;
            uniform float uPixelsPerUnit;
            uniform float uBias;
            uniform float uThickness;
            uniform float uStrength;
            out vec4 fragColor;
            void main() {
                ivec2 size = textureSize(uDepth, 0);
                ivec2 p0 = ivec2(gl_FragCoord.xy);
                float d0 = texelFetch(uDepth, p0, 0).r;
                float hits = 0.0;
                for (int i = 1; i <= 8; i++) {
                    float t = uRayLength * float(i) / 8.0;
                    ivec2 p = p0 + ivec2(floor(uDir.xy * (t * uPixelsPerUnit) + 0.5));
                    if (p.x < 0 || p.y < 0 || p.x >= size.x || p.y >= size.y) {
                        break;
                    }
                    float diff = (d0 + uDir.z * t) - texelFetch(uDepth, p, 0).r;
                    if (diff > uBias && diff < uThickness) {
                        hits += 1.0;
                    }
                }
                fragColor = vec4(1.0 - uStrength * hits / 8.0, 0.0, 0.0, 1.0);
            }
            """;

    private final double rayLength;
    private final double pixelsPerUnit;
    private final double bias;
    private final double thickness;
    private final double strength;

    /**
     * Erzeugt den Pass.
     *
     * @param rayLength     Gesamtlänge des Strahls in Welteinheiten (Meter)
     * @param pixelsPerUnit Pixel je Welteinheit
     * @param bias          Mindesttiefendifferenz gegen Selbstverschattung
     * @param thickness     maximale Tiefendifferenz, bis zu der ein Treffer zählt
     * @param strength      Stärke {@code 0..1} der Verdunklung
     * @throws IllegalArgumentException bei nicht positiven Längen, {@code thickness ≤ bias} oder Stärke außerhalb
     *                                  von {@code 0..1}
     */
    public ContactShadowPass(double rayLength, double pixelsPerUnit, double bias, double thickness,
                             double strength) {
        if (!(rayLength > 0) || !(pixelsPerUnit > 0) || bias < 0 || !(thickness > bias) || strength < 0
                || strength > 1) {
            throw new IllegalArgumentException("Ungültige Contact-Shadow-Konfiguration");
        }
        this.rayLength = rayLength;
        this.pixelsPerUnit = pixelsPerUnit;
        this.bias = bias;
        this.thickness = thickness;
        this.strength = strength;
    }

    /**
     * Berechnet die Sichtbarkeit eines Pixels.
     *
     * @param depth    lineare Tiefe, {@code width · height} Werte
     * @param width    Breite
     * @param height   Höhe
     * @param x        Spalte
     * @param y        Zeile
     * @param dirX     Lichtrichtung entlang der Spalten
     * @param dirY     Lichtrichtung entlang der Zeilen
     * @param dirDepth Tiefenanteil der Lichtrichtung
     * @return Sichtbarkeit {@code 1 − strength..1} ({@code 1} = unverdeckt)
     */
    public double visibility(float[] depth, int width, int height, int x, int y, double dirX, double dirY,
                             double dirDepth) {
        float d0 = depth[y * width + x];
        int hits = 0;
        for (int i = 1; i <= STEPS; i++) {
            double t = rayLength * i / STEPS;
            int px = x + (int) Math.floor(dirX * t * pixelsPerUnit + 0.5);
            int py = y + (int) Math.floor(dirY * t * pixelsPerUnit + 0.5);
            if (px < 0 || py < 0 || px >= width || py >= height) {
                break;
            }
            double diff = d0 + dirDepth * t - depth[py * width + px];
            if (diff > bias && diff < thickness) {
                hits++;
            }
        }
        return 1.0 - strength * hits / STEPS;
    }

    /**
     * Berechnet die Sichtbarkeit für den gesamten Puffer.
     *
     * @param depth    lineare Tiefe
     * @param width    Breite
     * @param height   Höhe
     * @param dirX     Lichtrichtung entlang der Spalten
     * @param dirY     Lichtrichtung entlang der Zeilen
     * @param dirDepth Tiefenanteil der Lichtrichtung
     * @return Sichtbarkeit je Pixel
     */
    public float[] render(float[] depth, int width, int height, double dirX, double dirY, double dirDepth) {
        float[] out = new float[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                out[y * width + x] = (float) visibility(depth, width, height, x, y, dirX, dirY, dirDepth);
            }
        }
        return out;
    }

    /**
     * Liefert die Strahllänge.
     *
     * @return Länge in Welteinheiten
     */
    public double rayLength() {
        return rayLength;
    }

    /**
     * Liefert die Pixeldichte.
     *
     * @return Pixel je Welteinheit
     */
    public double pixelsPerUnit() {
        return pixelsPerUnit;
    }

    /**
     * Liefert den Bias.
     *
     * @return Mindesttiefendifferenz
     */
    public double bias() {
        return bias;
    }

    /**
     * Liefert die maximale Trefferdicke.
     *
     * @return Tiefendifferenz
     */
    public double thickness() {
        return thickness;
    }

    /**
     * Liefert die Stärke.
     *
     * @return Stärke {@code 0..1}
     */
    public double strength() {
        return strength;
    }
}
