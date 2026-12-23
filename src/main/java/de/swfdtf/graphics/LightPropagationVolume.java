package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Light-Propagation-Volume ({@code #1713}): virtuelle Punktlichter einer Reflective Shadow Map werden als
 * SH-L1-Keulen in ein 3D-Gitter injiziert und iterativ an die sechs Nachbarzellen weitergegeben.
 *
 * <p>Alles entsteht zur Laufzeit (keine Lightmap). Die Ausbreitung läuft auf der CPU; {@link #upload} legt je
 * Farbkanal eine 3D-Textur an, {@link #GLSL} wertet sie aus. Zellen mit Geometrie leiten kein Licht weiter.</p>
 */
public final class LightPropagationVolume {

    /** GLSL-Funktion {@code vec3 lpv(vec3 p, vec3 n)} mit Uniforms {@code uR,uG,uB,uOrigin,uExtent,uCellArea}. */
    public static final String GLSL = """
            uniform sampler3D uR;
            uniform sampler3D uG;
            uniform sampler3D uB;
            uniform vec3 uOrigin;
            uniform vec3 uExtent;
            uniform float uCellArea;
            vec3 lpv(vec3 p, vec3 n) {
                vec3 uvw = (p - uOrigin) / uExtent;
                vec4 lobe = vec4(0.886227, -1.023328 * n);
                return max(vec3(dot(texture(uR, uvw), lobe), dot(texture(uG, uvw), lobe),
                                dot(texture(uB, uvw), lobe)), 0.0) / (3.14159265 * uCellArea);
            }
            """;

    /**
     * Virtuelles Punktlicht aus der Reflective Shadow Map.
     *
     * @param position Position
     * @param normal   Abstrahlrichtung
     * @param flux     Lichtstrom RGB
     */
    public record Vpl(Vector3f position, Vector3f normal, Vector3f flux) {
    }

    private static final int[][] DIRS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private final Vector3f origin;
    private final float cell;
    private final int size;
    private final float[] injected;
    private final float[] total;
    private final boolean[] blocked;

    /**
     * Erzeugt das Volumen.
     *
     * @param origin kleinste Ecke
     * @param cell   Zellkante
     * @param size   Zellen je Achse
     */
    public LightPropagationVolume(Vector3f origin, float cell, int size) {
        this.origin = new Vector3f(origin);
        this.cell = cell;
        this.size = size;
        this.injected = new float[size * size * size * 12];
        this.total = new float[injected.length];
        this.blocked = new boolean[size * size * size];
    }

    /**
     * Virtuelle Punktlichter eines sonnenbeschienenen Buntglasfensters.
     *
     * @param corner       Ecke der Scheibe
     * @param edgeU        erste Kante
     * @param edgeV        zweite Kante
     * @param inward       Richtung in den Raum
     * @param sun          Sonnenfarbe
     * @param transmission Glasfarbe
     * @param samples      Lichter je Kante
     * @return Lichter
     */
    public static List<Vpl> window(Vector3f corner, Vector3f edgeU, Vector3f edgeV, Vector3f inward, Vector3f sun,
            Vector3f transmission, int samples) {
        float area = new Vector3f(edgeU).cross(edgeV).length();
        Vector3f flux = new Vector3f(sun).mul(transmission).mul(area / (samples * samples));
        List<Vpl> out = new ArrayList<>();
        for (int i = 0; i < samples; i++) {
            for (int j = 0; j < samples; j++) {
                Vector3f p = new Vector3f(edgeU).mul((i + 0.5f) / samples).add(corner)
                        .add(new Vector3f(edgeV).mul((j + 0.5f) / samples));
                out.add(new Vpl(p, new Vector3f(inward).normalize(), flux));
            }
        }
        return out;
    }

    /**
     * Markiert eine Zelle als Geometrie.
     *
     * @param p Punkt in der Zelle
     */
    public void block(Vector3f p) {
        int i = index(p);
        if (i >= 0) {
            blocked[i] = true;
        }
    }

    /**
     * Injiziert die Lichter (ersetzt den vorigen Stand) und breitet sie aus.
     *
     * @param lights     virtuelle Lichter
     * @param iterations Ausbreitungsschritte
     */
    public void update(List<Vpl> lights, int iterations) {
        Arrays.fill(injected, 0);
        for (Vpl l : lights) {
            int i = index(new Vector3f(l.normal()).mul(cell * 0.5f).add(l.position()));
            if (i >= 0) {
                addLobe(injected, i, l.normal(), l.flux().x, l.flux().y, l.flux().z);
            }
        }
        float[] current = injected.clone();
        System.arraycopy(injected, 0, total, 0, total.length);
        for (int it = 0; it < iterations; it++) {
            float[] next = new float[current.length];
            for (int i = 0; i < blocked.length; i++) {
                int x = i % size;
                int y = i / size % size;
                int z = i / (size * size);
                for (int[] d : DIRS) {
                    int sx = x - d[0];
                    int sy = y - d[1];
                    int sz = z - d[2];
                    if (blocked[i] || sx < 0 || sy < 0 || sz < 0 || sx >= size || sy >= size || sz >= size) {
                        continue;
                    }
                    int s = (sx + size * (sy + size * sz)) * 12;
                    Vector3f dir = new Vector3f(d[0], d[1], d[2]);
                    float[] flux = new float[3];
                    for (int c = 0; c < 3; c++) {
                        int a = s + c * 4;
                        float along = current[a + 1] * dir.x + current[a + 2] * dir.y + current[a + 3] * dir.z;
                        flux[c] = Math.max(0, current[a] * 0.282095f + 0.488603f * along) * 0.4f;
                    }
                    addLobe(next, i, dir, flux[0], flux[1], flux[2]);
                }
            }
            for (int i = 0; i < total.length; i++) {
                total[i] += next[i];
            }
            current = next;
        }
    }

    private static void addLobe(float[] target, int cellIndex, Vector3f n, float r, float g, float b) {
        float[] flux = {r, g, b};
        for (int c = 0; c < 3; c++) {
            int at = cellIndex * 12 + c * 4;
            target[at] += 0.886227f * flux[c];
            target[at + 1] += 1.023328f * n.x * flux[c];
            target[at + 2] += 1.023328f * n.y * flux[c];
            target[at + 3] += 1.023328f * n.z * flux[c];
        }
    }

    private int index(Vector3f p) {
        int x = (int) Math.floor((p.x - origin.x) / cell);
        int y = (int) Math.floor((p.y - origin.y) / cell);
        int z = (int) Math.floor((p.z - origin.z) / cell);
        return x < 0 || y < 0 || z < 0 || x >= size || y >= size || z >= size ? -1 : x + size * (y + size * z);
    }

    /**
     * Lädt das Volumen als drei 3D-Texturen (R, G, B) und setzt die Uniforms von {@link #GLSL}.
     *
     * @param program aktives Programm
     * @return Textur-IDs (Aufrufer gibt sie frei)
     */
    public int[] upload(ShaderProgram program) {
        int[] tex = new int[3];
        String[] names = {"uR", "uG", "uB"};
        float[] channel = new float[blocked.length * 4];
        for (int c = 0; c < 3; c++) {
            for (int i = 0; i < blocked.length; i++) {
                System.arraycopy(total, i * 12 + c * 4, channel, i * 4, 4);
            }
            org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0 + c);
            tex[c] = GL11.glGenTextures();
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, tex[c]);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
            GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_RGBA32F, size, size, size, 0, GL11.GL_RGBA,
                    GL11.GL_FLOAT, channel);
            program.setUniformInt(names[c], c);
        }
        PassGl.uniform(program.getProgramId(), "uOrigin", origin.x, origin.y, origin.z);
        float e = cell * size;
        PassGl.uniform(program.getProgramId(), "uExtent", e, e, e);
        program.setUniformFloat("uCellArea", cell * cell);
        return tex;
    }
}
