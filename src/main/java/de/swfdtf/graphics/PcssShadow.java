package de.swfdtf.graphics;

import java.util.Locale;
import java.util.Random;

/**
 * Percentage-Closer Soft Shadows mit Blocker-Search ({@code #1630}, Fernando 2005): Je Pixel wird der mittlere
 * Okkluder-Abstand zur Lichtquelle bestimmt und der Poisson-Disk-Filterradius der Schattenabfrage daraus
 * physikalisch skaliert — die Penumbra weitet sich mit dem Abstand zwischen Okkluder und Empfänger auf, Kontaktschatten
 * bleiben scharf.
 *
 * <p>Ablauf je Empfängerpunkt {@code (u, v, dR)} ({@code dR} = lineare Tiefe zur Lichtquelle):</p>
 * <ol>
 *   <li><b>Blocker-Search:</b> {@link Settings#blockerSamples()} Poisson-Taps im Radius
 *       {@link Settings#searchRadiusUv()}; Texel mit {@code d < dR − bias} sind Blocker, {@code dB} ist ihr
 *       Mittelwert. Ohne Blocker ist der Punkt beleuchtet ({@code 1}).</li>
 *   <li><b>Penumbra:</b> Filterradius {@code r = lightSizeUv · (dR − dB)} (orthografisch/direktional) bzw.
 *       {@code r = lightSizeUv · (dR − dB) / dB} (perspektivisch, Punkt-/Spotlicht).</li>
 *   <li><b>PCF:</b> {@link Settings#filterSamples()} Poisson-Taps im Radius {@code r}; Ergebnis ist der beleuchtete
 *       Anteil.</li>
 * </ol>
 *
 * <p>Die Klasse enthält die CPU-Referenz ({@link #shadow}) und denselben Algorithmus als GLSL-Fragment-Baustein
 * ({@link #glsl(Settings)}). Die Schattenkarte enthält <em>lineare</em> Tiefe (kein Hardware-Vergleich), die
 * Abfrage nutzt {@code NEAREST}-Zugriffe auf Texelmitten.</p>
 */
public final class PcssShadow {

    /** Maximale Anzahl Poisson-Taps. */
    public static final int MAX_SAMPLES = 128;

    private static final float[] POISSON = buildPoissonDisk(MAX_SAMPLES, 1630L);

    private PcssShadow() {
    }

    /**
     * Parameter des Verfahrens.
     *
     * @param lightSizeUv     Lichtgröße in UV je Tiefeneinheit (orthografisch: Tangens des halben Lichtwinkels)
     * @param searchRadiusUv  Suchradius der Blocker-Search in UV
     * @param blockerSamples  Anzahl Taps der Blocker-Search ({@code 1..}{@value #MAX_SAMPLES})
     * @param filterSamples   Anzahl Taps des PCF ({@code 1..}{@value #MAX_SAMPLES})
     * @param bias            Tiefenversatz gegen Selbstverschattung
     * @param perspective     {@code true}: Penumbra zusätzlich durch {@code dB} geteilt (Punkt-/Spotlicht)
     */
    public record Settings(float lightSizeUv, float searchRadiusUv, int blockerSamples, int filterSamples,
                           float bias, boolean perspective) {

        /**
         * Prüft die Parameter.
         *
         * @param lightSizeUv    Lichtgröße
         * @param searchRadiusUv Suchradius
         * @param blockerSamples Blocker-Taps
         * @param filterSamples  PCF-Taps
         * @param bias           Tiefenversatz
         * @param perspective    perspektivisches Licht
         */
        public Settings {
            if (lightSizeUv < 0.0f || searchRadiusUv <= 0.0f || bias < 0.0f
                    || blockerSamples < 1 || blockerSamples > MAX_SAMPLES
                    || filterSamples < 1 || filterSamples > MAX_SAMPLES) {
                throw new IllegalArgumentException("ungültige PCSS-Parameter");
            }
        }
    }

    /**
     * Schattenkarte mit linearer Tiefe zur Lichtquelle.
     *
     * @param size  Kantenlänge (quadratisch)
     * @param depth lineare Tiefe, Zeile 0 zuerst ({@code size · size}); »kein Okkluder« = ein Wert größer als jeder
     *              Empfänger
     */
    public record ShadowMap(int size, float[] depth) {

        /**
         * Prüft die Größe.
         *
         * @param size  Kantenlänge
         * @param depth Tiefenwerte
         */
        public ShadowMap {
            if (size < 1 || depth.length != size * size) {
                throw new IllegalArgumentException("Schattenkarte " + size + "² passt nicht zu " + depth.length);
            }
        }

        /**
         * Liest die Tiefe an einer UV-Koordinate (nächster Texel, an den Rändern geklemmt).
         *
         * @param u horizontale Koordinate {@code 0..1}
         * @param v vertikale Koordinate {@code 0..1}
         * @return Tiefe
         */
        public float at(float u, float v) {
            int x = Math.min(size - 1, Math.max(0, (int) Math.floor(u * size)));
            int y = Math.min(size - 1, Math.max(0, (int) Math.floor(v * size)));
            return depth[y * size + x];
        }
    }

    /**
     * Liefert die Poisson-Disk-Taps (Einheitskreis, Mitchell-Best-Candidate mit festem Seed).
     *
     * @return {@code x0, y0, x1, y1, …} ({@value #MAX_SAMPLES} Punkte)
     */
    public static float[] poissonDisk() {
        return POISSON.clone();
    }

    private static float[] buildPoissonDisk(int count, long seed) {
        Random random = new Random(seed);
        float[] pts = new float[count * 2];
        for (int i = 0; i < count; i++) {
            float bestX = 0.0f;
            float bestY = 0.0f;
            float bestDist = -1.0f;
            int candidates = i == 0 ? 1 : 24;
            for (int c = 0; c < candidates; c++) {
                double r = Math.sqrt(random.nextDouble());
                double a = random.nextDouble() * 2.0 * Math.PI;
                float x = (float) (r * Math.cos(a));
                float y = (float) (r * Math.sin(a));
                float nearest = Float.MAX_VALUE;
                for (int j = 0; j < i; j++) {
                    float dx = x - pts[j * 2];
                    float dy = y - pts[j * 2 + 1];
                    nearest = Math.min(nearest, dx * dx + dy * dy);
                }
                if (i == 0 || nearest > bestDist) {
                    bestDist = nearest;
                    bestX = x;
                    bestY = y;
                }
            }
            pts[i * 2] = bestX;
            pts[i * 2 + 1] = bestY;
        }
        return pts;
    }

    /**
     * Berechnet die Penumbra-Breite (Radius des Filterkerns) für gegebenen Okkluder-/Empfängerabstand.
     *
     * @param settings   Parameter
     * @param receiver   Tiefe des Empfängers
     * @param avgBlocker mittlere Blocker-Tiefe
     * @return Filterradius in UV
     */
    public static float penumbraRadius(Settings settings, float receiver, float avgBlocker) {
        float r = settings.lightSizeUv() * (receiver - avgBlocker);
        return settings.perspective() ? r / avgBlocker : r;
    }

    /**
     * Liefert den beleuchteten Anteil eines Empfängerpunkts (CPU-Referenz).
     *
     * @param map      Schattenkarte
     * @param settings Parameter
     * @param u        Empfänger-U
     * @param v        Empfänger-V
     * @param receiver Empfängertiefe
     * @return {@code 0} (voll im Schatten) bis {@code 1} (voll beleuchtet)
     */
    public static float shadow(ShadowMap map, Settings settings, float u, float v, float receiver) {
        float blockerSum = 0.0f;
        int blockers = 0;
        for (int i = 0; i < settings.blockerSamples(); i++) {
            float d = map.at(u + POISSON[i * 2] * settings.searchRadiusUv(),
                    v + POISSON[i * 2 + 1] * settings.searchRadiusUv());
            if (d < receiver - settings.bias()) {
                blockerSum += d;
                blockers++;
            }
        }
        if (blockers == 0) {
            return 1.0f;
        }
        float radius = penumbraRadius(settings, receiver, blockerSum / blockers);
        int lit = 0;
        for (int i = 0; i < settings.filterSamples(); i++) {
            float d = map.at(u + POISSON[i * 2] * radius, v + POISSON[i * 2 + 1] * radius);
            if (d >= receiver - settings.bias()) {
                lit++;
            }
        }
        return (float) lit / settings.filterSamples();
    }

    /**
     * Erzeugt den GLSL-Baustein (GLSL 3.30): {@code float pcssShadow(sampler2D map, int mapSize, vec2 uv, float
     * receiverDepth)} mit denselben Poisson-Taps und derselben Rechnung wie {@link #shadow}.
     *
     * @param settings Parameter (werden als Konstanten eingesetzt)
     * @return GLSL-Quelltext ohne {@code #version}
     */
    public static String glsl(Settings settings) {
        StringBuilder sb = new StringBuilder();
        sb.append("const vec2 PCSS_POISSON[").append(MAX_SAMPLES).append("] = vec2[").append(MAX_SAMPLES)
                .append("](\n");
        for (int i = 0; i < MAX_SAMPLES; i++) {
            sb.append(String.format(Locale.ROOT, "        vec2(%.9f, %.9f)%s%n", POISSON[i * 2], POISSON[i * 2 + 1],
                    i + 1 < MAX_SAMPLES ? "," : ""));
        }
        sb.append(");\n");
        sb.append(String.format(Locale.ROOT, "const float PCSS_LIGHT = %.9f;%n", settings.lightSizeUv()));
        sb.append(String.format(Locale.ROOT, "const float PCSS_SEARCH = %.9f;%n", settings.searchRadiusUv()));
        sb.append(String.format(Locale.ROOT, "const float PCSS_BIAS = %.9f;%n", settings.bias()));
        sb.append("const int PCSS_BLOCKERS = ").append(settings.blockerSamples()).append(";\n");
        sb.append("const int PCSS_FILTER = ").append(settings.filterSamples()).append(";\n");
        sb.append("const bool PCSS_PERSPECTIVE = ").append(settings.perspective()).append(";\n");
        sb.append("""
                float pcssDepth(sampler2D map, int mapSize, vec2 uv) {
                    ivec2 t = clamp(ivec2(floor(uv * float(mapSize))), ivec2(0), ivec2(mapSize - 1));
                    return texelFetch(map, t, 0).r;
                }
                float pcssShadow(sampler2D map, int mapSize, vec2 uv, float receiver) {
                    float blockerSum = 0.0;
                    int blockers = 0;
                    for (int i = 0; i < PCSS_BLOCKERS; i++) {
                        float d = pcssDepth(map, mapSize, uv + PCSS_POISSON[i] * PCSS_SEARCH);
                        if (d < receiver - PCSS_BIAS) {
                            blockerSum += d;
                            blockers++;
                        }
                    }
                    if (blockers == 0) {
                        return 1.0;
                    }
                    float avg = blockerSum / float(blockers);
                    float radius = PCSS_LIGHT * (receiver - avg);
                    if (PCSS_PERSPECTIVE) {
                        radius = radius / avg;
                    }
                    int lit = 0;
                    for (int i = 0; i < PCSS_FILTER; i++) {
                        float d = pcssDepth(map, mapSize, uv + PCSS_POISSON[i] * radius);
                        if (d >= receiver - PCSS_BIAS) {
                            lit++;
                        }
                    }
                    return float(lit) / float(PCSS_FILTER);
                }
                """);
        return sb.toString();
    }
}
