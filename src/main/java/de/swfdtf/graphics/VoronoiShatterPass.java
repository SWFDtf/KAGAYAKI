package de.swfdtf.graphics;

/**
 * Prozeduraler Voronoi-Bruch ({@code #1469}): Zerlegt ein Sprite in {@code cells x cells} Scherben, verschiebt sie
 * und bricht das Licht an den Kanten. Die Stützpunkte stammen aus einem Ganzzahl-Hash über Zelle und Saat
 * (reproduzierbar auf CPU und GPU) und wiederholen sich mit der Gitterweite, die Grenzen schließen also an den
 * Rändern nahtlos ab. Ohne Versatz und Brechung entsteht bitgenau das Originalbild.
 */
public final class VoronoiShatterPass {

    /**
     * Fragment-Shader. {@code uExplode} ist der größte Scherbenversatz in Zellbreiten (höchstens 1),
     * {@code uRefract} die Verschiebung der Abtastung innerhalb {@code uEdgeWidth} (Zelleinheiten).
     * {@code uDebug = 1} schreibt Zellindex {@code (x, y)} und Kantenabstand statt Farbe.
     */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uSprite;
            uniform int uCells;
            uniform uint uSeed;
            uniform float uExplode;
            uniform float uRefract;
            uniform float uEdgeWidth;
            uniform int uDebug;
            out vec4 fragColor;
            uint hash(ivec2 c, uint salt) {
                uvec2 w = uvec2((c % uCells + uCells) % uCells);
                uint h = (w.x * 1597334673u) ^ (w.y * 3812015801u) ^ ((uSeed + salt) * 2654435761u);
                h *= 1274126177u;
                return h ^ (h >> 16u);
            }
            vec2 site(ivec2 c, uint salt) {
                uint h = hash(c, salt);
                return vec2(float(h & 0xFFFFu), float(h >> 16u)) / 65536.0;
            }
            ivec2 nearest(vec2 p, out vec2 delta) {
                ivec2 base = ivec2(floor(p));
                float best = 1e9;
                ivec2 cell = base;
                for (int y = -2; y <= 2; y++) {
                    for (int x = -2; x <= 2; x++) {
                        ivec2 c = base + ivec2(x, y);
                        vec2 r = vec2(c) + site(c, 0u) - p;
                        float d = dot(r, r);
                        if (d < best) {
                            best = d;
                            cell = c;
                            delta = r;
                        }
                    }
                }
                return cell;
            }
            vec3 edge(vec2 p, ivec2 cell, vec2 delta) {
                float best = 1e9;
                vec2 normal = vec2(0.0);
                for (int y = -2; y <= 2; y++) {
                    for (int x = -2; x <= 2; x++) {
                        ivec2 c = cell + ivec2(x, y);
                        if (c != cell) {
                            vec2 r = vec2(c) + site(c, 0u) - p;
                            vec2 n = normalize(r - delta);
                            float d = dot(0.5 * (delta + r), n);
                            if (d < best) {
                                best = d;
                                normal = n;
                            }
                        }
                    }
                }
                return vec3(normal, best);
            }
            void main() {
                vec2 p = vUv * float(uCells);
                vec2 delta;
                ivec2 base = ivec2(floor(p));
                bool found = uExplode <= 0.0;
                vec2 q = p;
                ivec2 cell = nearest(p, delta);
                for (int y = -2; y <= 2 && !found; y++) {
                    for (int x = -2; x <= 2 && !found; x++) {
                        ivec2 c = base + ivec2(x, y);
                        vec2 candidate = p - (site(c, 7u) * 2.0 - 1.0) * uExplode;
                        vec2 d;
                        if (nearest(candidate, d) == c && all(greaterThanEqual(candidate, vec2(0.0)))
                                && all(lessThanEqual(candidate, vec2(float(uCells))))) {
                            found = true;
                            q = candidate;
                            cell = c;
                            delta = d;
                        }
                    }
                }
                if (!found) {
                    fragColor = vec4(0.0);
                    return;
                }
                vec3 e = edge(q, cell, delta);
                if (uDebug == 1) {
                    fragColor = vec4(vec2((cell % uCells + uCells) % uCells), e.z, 1.0);
                    return;
                }
                vec2 bend = e.z < uEdgeWidth ? e.xy * uRefract * (1.0 - e.z / uEdgeWidth) : vec2(0.0);
                fragColor = texture(uSprite, q / float(uCells) + bend);
            }
            """;

    private VoronoiShatterPass() {
    }

    /**
     * CPU-Referenz der Zellzuordnung.
     *
     * @param u     U in {@code [0, 1]}
     * @param v     V in {@code [0, 1]}
     * @param cells Zellen je Achse
     * @param seed  Zufallssaat
     * @return Index {@code y * cells + x} der (umgebrochenen) Zelle
     */
    public static int cellAt(float u, float v, int cells, int seed) {
        float px = u * cells;
        float py = v * cells;
        int bx = (int) Math.floor(px);
        int by = (int) Math.floor(py);
        float best = Float.MAX_VALUE;
        int id = 0;
        for (int y = by - 2; y <= by + 2; y++) {
            for (int x = bx - 2; x <= bx + 2; x++) {
                int wx = Math.floorMod(x, cells);
                int wy = Math.floorMod(y, cells);
                int h = (wx * 1597334673) ^ (wy * (int) 3812015801L) ^ (seed * (int) 2654435761L);
                h *= 1274126177;
                h ^= h >>> 16;
                float rx = x + (h & 0xFFFF) / 65536f - px;
                float ry = y + (h >>> 16) / 65536f - py;
                float d = rx * rx + ry * ry;
                if (d < best) {
                    best = d;
                    id = wy * cells + wx;
                }
            }
        }
        return id;
    }
}
