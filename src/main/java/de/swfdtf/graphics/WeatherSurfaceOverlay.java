package de.swfdtf.graphics;

/**
 * Nässe- und Schnee-Overlay für PBR-Materialien, gesteuert über globale Wetterwerte ({@code #1684}).
 *
 * <p>Überdachte Stellen erkennt eine Vertikal-Occlusion-Karte: je Zelle die Höhe des höchsten Hindernisses.
 * Liegt ein Punkt darunter, sind Schnee- und Nässemaske exakt {@code 0}. Dieselbe Karte liegt im Shader als
 * {@code R32F}-Textur vor.</p>
 */
public final class WeatherSurfaceOverlay {

    private static final float BIAS = 0.01f;

    /**
     * Fragment-Funktion {@code applyWeather}: verändert Albedo, Roughness und Normale und liefert die
     * Schneemaske. {@code uOcclusion} bildet {@code (world.xz - uOrigin) / uSize} ab.
     */
    public static final String FUNCTION_GLSL = """
            uniform sampler2D uOcclusion;
            uniform vec2 uOrigin;
            uniform vec2 uSize;
            uniform float uWetness;
            uniform float uSnow;
            uniform float uTime;

            vec2 rainRipple(vec2 xz, float time) {
                vec2 cell = floor(xz * 4.0);
                vec2 d = fract(xz * 4.0) - 0.5;
                float phase = fract(time + fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453));
                float r = length(d);
                float wave = sin((r - phase * 0.5) * 60.0) * (1.0 - phase) * step(abs(r - phase * 0.5), 0.05);
                return d / max(r, 1e-4) * wave * 0.3;
            }

            float applyWeather(vec3 world, inout vec3 albedo, inout float rough, inout vec3 n) {
                float roof = texture(uOcclusion, (world.xz - uOrigin) / uSize).r;
                float exposed = world.y >= roof - 0.01 ? 1.0 : 0.0;
                float wet = uWetness * exposed;
                albedo *= mix(1.0, 0.6, wet);
                rough = mix(rough, 0.05, wet);
                vec2 ripple = rainRipple(world.xz, uTime) * wet * step(0.9, n.y);
                n = normalize(n + vec3(ripple.x, 0.0, ripple.y));
                float snow = uSnow * exposed * smoothstep(0.5, 0.9, n.y);
                albedo = mix(albedo, vec3(0.92, 0.94, 0.98), snow);
                rough = mix(rough, 0.8, snow);
                return snow;
            }
            """;

    private final float originX;
    private final float originZ;
    private final float cellSize;
    private final int columns;
    private final int rows;
    private final float[] roof;

    /**
     * Erzeugt eine leere Occlusion-Karte.
     *
     * @param originX Weltkoordinate X der ersten Zelle
     * @param originZ Weltkoordinate Z der ersten Zelle
     * @param cellSize Kantenlänge einer Zelle
     * @param columns Zellen in X
     * @param rows Zellen in Z
     */
    public WeatherSurfaceOverlay(float originX, float originZ, float cellSize, int columns, int rows) {
        if (cellSize <= 0f || columns <= 0 || rows <= 0) {
            throw new IllegalArgumentException("Zellgröße und Zellzahl müssen positiv sein");
        }
        this.originX = originX;
        this.originZ = originZ;
        this.cellSize = cellSize;
        this.columns = columns;
        this.rows = rows;
        this.roof = new float[columns * rows];
        java.util.Arrays.fill(roof, -1e30f);
    }

    /**
     * Trägt ein Hindernis (Dach) als Rechteck mit Oberkante ein.
     *
     * @param minX linke Kante
     * @param minZ vordere Kante
     * @param maxX rechte Kante
     * @param maxZ hintere Kante
     * @param height Höhe des Hindernisses
     */
    public void addOccluder(float minX, float minZ, float maxX, float maxZ, float height) {
        for (int z = 0; z < rows; z++) {
            float cz = originZ + (z + 0.5f) * cellSize;
            for (int x = 0; x < columns; x++) {
                float cx = originX + (x + 0.5f) * cellSize;
                if (cx >= minX && cx <= maxX && cz >= minZ && cz <= maxZ) {
                    roof[z * columns + x] = Math.max(roof[z * columns + x], height);
                }
            }
        }
    }

    /**
     * Schneemaske eines Punkts (CPU-Referenz).
     *
     * @param x Welt X
     * @param y Welt Y
     * @param z Welt Z
     * @param normalY Y-Anteil der normierten Flächennormale
     * @param amount globale Schneemenge in {@code [0, 1]}
     * @return Maske; {@code 0} unter einem Dach
     */
    public float snowMask(float x, float y, float z, float normalY, float amount) {
        float t = Math.clamp((normalY - 0.5f) / 0.4f, 0f, 1f);
        return isExposed(x, y, z) ? amount * t * t * (3f - 2f * t) : 0f;
    }

    /**
     * Prüft, ob von oben nichts über dem Punkt liegt.
     *
     * @param x Welt X
     * @param y Welt Y
     * @param z Welt Z
     * @return {@code true}, wenn der Punkt dem Wetter ausgesetzt ist
     */
    public boolean isExposed(float x, float y, float z) {
        int cx = (int) Math.floor((x - originX) / cellSize);
        int cz = (int) Math.floor((z - originZ) / cellSize);
        boolean inside = cx >= 0 && cx < columns && cz >= 0 && cz < rows;
        return !inside || y >= roof[cz * columns + cx] - BIAS;
    }

    /**
     * Karte für die {@code R32F}-Textur (Zeile = Z).
     *
     * @return Kopie der Hindernishöhen
     */
    public float[] occlusionHeights() {
        return roof.clone();
    }
}
