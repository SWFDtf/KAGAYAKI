package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5D-Billboard-Shadow-Caster-Proxy ({@code #1633}): Silhouette-Cutout-Extrusion für 2D-Charaktere.
 *
 * <p>Ein kamera-zugewandtes Sprite würde bei seitlichem Licht kantenparallel gesehen und seinen Schatten verlieren.
 * Der Proxy ist stattdessen eine <b>lichtausgerichtete</b> Ebene: sie enthält die Welt-Hoch-Achse der Figur, ihre
 * Normale zeigt horizontal zur Sonne (Azimut folgt der Lichtrichtung), und sie trägt das Alpha-Test-Cutout des
 * Sprites ({@link AlphaMask}). Rendert man diese Ebene in alle Shadow-Cascades, entsteht auf den Empfängern (z. B.
 * Treppenstufen) die korrekte schräg projizierte Silhouette der Figur — unabhängig vom Sonnenazimut, mit der
 * perspektivischen Streckung durch den Lichteinfallswinkel.</p>
 *
 * <p>Die Klasse ist ein {@link CascadedShadowMaps.CasterScene}: {@link #firstHit} schneidet den Lichtstrahl mit den
 * Proxy-Ebenen (Alpha-Test) und einer optionalen statischen Szene und liefert den nächsten Treffer, wie ihn die
 * Rasterisierung der Cascade-Tiefenpässe ergibt. {@link GlPass} zeichnet dieselben Proxys mit Alpha-Test in einen
 * Tiefenpuffer.</p>
 */
public final class BillboardShadowProxy implements CascadedShadowMaps.CasterScene {

    /** Mindestlänge der horizontalen Lichtkomponente, unterhalb derer die Blickrichtung der Figur gilt. */
    private static final double MIN_HORIZONTAL = 1e-3;

    /** GLSL-330-Vertex-Shader: Proxy-Quad aus {@code gl_VertexID} (Triangle-Strip) in Licht-Clip-Koordinaten. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            uniform mat4 uLightViewProj;
            uniform vec4 uFeet;
            uniform vec4 uRight;
            uniform vec4 uUp;
            out vec2 vUv;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1), float((gl_VertexID >> 1) & 1));
                vec3 world = uFeet.xyz + uRight.xyz * (c.x - 0.5) + uUp.xyz * c.y;
                vUv = vec2(c.x, 1.0 - c.y);
                gl_Position = uLightViewProj * vec4(world, 1.0);
            }
            """;

    /** GLSL-330-Fragment-Shader: Alpha-Test des Cutouts; geschrieben wird nur Tiefe. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uColor;
            uniform float uAlphaCutoff;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                if (texture(uColor, vUv).a < uAlphaCutoff) {
                    discard;
                }
                fragColor = vec4(1.0);
            }
            """;

    /**
     * Alpha-Maske eines Sprites (Zeile 0 = Oberkante).
     *
     * @param width  Breite in Texeln
     * @param height Höhe in Texeln
     * @param opaque {@code width·height} Flags, {@code true} = undurchsichtig (Alpha über der Schwelle)
     */
    public record AlphaMask(int width, int height, boolean[] opaque) {

        /**
         * Erzeugt eine Maske aus Alpha-Werten.
         *
         * @param width   Breite
         * @param height  Höhe
         * @param alpha   Alpha je Texel ({@code 0..1})
         * @param cutoff  Alpha-Schwelle des Tests
         * @return Maske
         */
        public static AlphaMask fromAlpha(int width, int height, float[] alpha, float cutoff) {
            boolean[] flags = new boolean[width * height];
            for (int i = 0; i < flags.length; i++) {
                flags[i] = alpha[i] >= cutoff;
            }
            return new AlphaMask(width, height, flags);
        }

        /**
         * Tastet die Maske ab.
         *
         * @param u horizontal {@code 0..1}
         * @param v vertikal {@code 0..1} (0 = Oberkante)
         * @return {@code true}, wenn der Texel undurchsichtig ist
         */
        public boolean opaqueAt(double u, double v) {
            if (u < 0.0 || u >= 1.0 || v < 0.0 || v >= 1.0) {
                return false;
            }
            int x = (int) (u * width);
            int y = (int) (v * height);
            return opaque[y * width + x];
        }
    }

    /**
     * Ein Charakter-Sprite als Schattenwerfer.
     *
     * @param feet        Fußpunkt (Mitte der Unterkante, Welt)
     * @param width       Breite in Metern
     * @param height      Höhe in Metern
     * @param cameraRight Rechtsachse der Kamera (bestimmt die Spiegelrichtung des Cutouts)
     * @param mask        Alpha-Maske
     */
    public record Sprite(Vec3 feet, double width, double height, Vec3 cameraRight, AlphaMask mask) {
    }

    /**
     * Lichtausgerichtete Proxy-Ebene eines Sprites.
     *
     * @param sprite Quell-Sprite
     * @param normal horizontale Ebenennormale (zur Sonne)
     * @param right  Rechtsachse der Ebene in Richtung der Kamera-Rechtsachse
     */
    public record Proxy(Sprite sprite, Vec3 normal, Vec3 right) {
    }

    private final CascadedShadowMaps.CasterScene staticScene;
    private final List<Sprite> sprites = new ArrayList<>();
    private List<Proxy> proxies = List.of();
    private Vec3 lightDirection = new Vec3(0, -1, 0);

    /**
     * Erzeugt den Proxy-Satz.
     *
     * @param staticScene statische Schattenwerfer (z. B. Treppe) oder {@code null}
     */
    public BillboardShadowProxy(CascadedShadowMaps.CasterScene staticScene) {
        this.staticScene = staticScene;
    }

    /**
     * Registriert ein Sprite.
     *
     * @param sprite Sprite
     * @return dieser Proxy-Satz
     */
    public BillboardShadowProxy add(Sprite sprite) {
        sprites.add(sprite);
        orient(lightDirection);
        return this;
    }

    /**
     * Richtet alle Proxys am Licht aus (je Bild vor dem Cascade-Rendering aufrufen, z. B. bei rotierender Sonne).
     *
     * @param lightDir Richtung, in die das Licht scheint
     */
    public void orient(Vec3 lightDir) {
        this.lightDirection = lightDir.normalize();
        List<Proxy> out = new ArrayList<>(sprites.size());
        for (Sprite s : sprites) {
            out.add(orientProxy(s, lightDirection));
        }
        this.proxies = out;
    }

    /**
     * Berechnet die lichtausgerichtete Proxy-Ebene eines Sprites.
     *
     * @param sprite   Sprite
     * @param lightDir Lichtrichtung (normiert)
     * @return Proxy; bei (fast) senkrechtem Licht behält die Ebene die Ausrichtung der Kamera-Rechtsachse
     */
    public static Proxy orientProxy(Sprite sprite, Vec3 lightDir) {
        double hx = -lightDir.x();
        double hz = -lightDir.z();
        double len = Math.hypot(hx, hz);
        Vec3 normal;
        if (len < MIN_HORIZONTAL) {
            normal = Vec3.UNIT_Y.cross(sprite.cameraRight()).normalize();
        } else {
            normal = new Vec3(hx / len, 0.0, hz / len);
        }
        Vec3 right = Vec3.UNIT_Y.cross(normal).normalize();
        if (right.dot(sprite.cameraRight()) < 0.0) {
            right = right.negate();
        }
        return new Proxy(sprite, normal, right);
    }

    /**
     * Liefert die aktuell ausgerichteten Proxys.
     *
     * @return unveränderliche Liste
     */
    public List<Proxy> proxies() {
        return List.copyOf(proxies);
    }

    /**
     * Schneidet einen Strahl mit einer Proxy-Ebene und prüft den Alpha-Test.
     *
     * @param proxy     Proxy
     * @param origin    Strahlursprung
     * @param direction Strahlrichtung
     * @param maxT      maximale Strecke
     * @return Strecke bis zum undurchsichtigen Treffer oder {@code Double.POSITIVE_INFINITY}
     */
    public static double hitProxy(Proxy proxy, Vec3 origin, Vec3 direction, double maxT) {
        double denom = direction.dot(proxy.normal());
        if (Math.abs(denom) < 1e-9) {
            return Double.POSITIVE_INFINITY;
        }
        Sprite s = proxy.sprite();
        double t = s.feet().sub(origin).dot(proxy.normal()) / denom;
        if (t < 0.0 || t > maxT) {
            return Double.POSITIVE_INFINITY;
        }
        Vec3 rel = origin.addScaled(direction, t).sub(s.feet());
        double u = rel.dot(proxy.right()) / s.width() + 0.5;
        double v = 1.0 - rel.y() / s.height();
        return s.mask().opaqueAt(u, v) ? t : Double.POSITIVE_INFINITY;
    }

    @Override
    public double firstHit(Vec3 origin, Vec3 direction, double maxT) {
        double best = staticScene == null ? Double.POSITIVE_INFINITY : staticScene.firstHit(origin, direction, maxT);
        for (Proxy p : proxies) {
            best = Math.min(best, hitProxy(p, origin, direction, maxT));
        }
        return best;
    }

    /**
     * Prüft, ob die Proxy-Ebene eines Sprites das Licht-Fenster einer Cascade berührt (Rendern in jede Cascade,
     * die den Werfer überlappt).
     *
     * @param proxy   Proxy
     * @param cascade Cascade-Zustand nach {@link CascadedShadowMaps#update}
     * @param lightRight Rechtsachse des Licht-Raums
     * @param lightUp    Hochachse des Licht-Raums
     * @return {@code true}, wenn die Proxy-Ebene im Fenster der Cascade liegt
     */
    public static boolean overlapsCascade(Proxy proxy, CascadedShadowMaps.Cascade cascade, Vec3 lightRight,
                                          Vec3 lightUp) {
        Sprite s = proxy.sprite();
        double minU = Double.POSITIVE_INFINITY;
        double maxU = Double.NEGATIVE_INFINITY;
        double minV = Double.POSITIVE_INFINITY;
        double maxV = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            Vec3 corner = s.feet().addScaled(proxy.right(), (i & 1) == 0 ? -0.5 * s.width() : 0.5 * s.width())
                    .add(new Vec3(0.0, (i & 2) == 0 ? 0.0 : s.height(), 0.0));
            double u = corner.dot(lightRight);
            double v = corner.dot(lightUp);
            minU = Math.min(minU, u);
            maxU = Math.max(maxU, u);
            minV = Math.min(minV, v);
            maxV = Math.max(maxV, v);
        }
        double size = 2.0 * cascade.radius();
        return maxU >= cascade.originU() && minU <= cascade.originU() + size && maxV >= cascade.originV()
                && minV <= cascade.originV() + size;
    }

    /** GPU-Ausführung: zeichnet einen Proxy mit Alpha-Test in den gebundenen Tiefenpuffer. */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Zeichnet den Proxy eines Sprites.
         *
         * @param proxy          Proxy
         * @param colorTex       Sprite-Textur (Alpha = Cutout)
         * @param lightViewProj  Licht-View-Projektion der Cascade (16 Floats, column-major)
         * @param alphaCutoff    Alpha-Schwelle
         */
        public void draw(Proxy proxy, int colorTex, float[] lightViewProj, float alphaCutoff) {
            Sprite s = proxy.sprite();
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LESS);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_CULL_FACE);
            program.bind();
            program.setUniformMat4("uLightViewProj", lightViewProj);
            program.setUniformVec4("uFeet", (float) s.feet().x(), (float) s.feet().y(), (float) s.feet().z(), 1f);
            Vec3 right = proxy.right().scale(s.width());
            program.setUniformVec4("uRight", (float) right.x(), (float) right.y(), (float) right.z(), 0f);
            program.setUniformVec4("uUp", 0f, (float) s.height(), 0f, 0f);
            program.setUniformInt("uColor", 0);
            program.setUniformFloat("uAlphaCutoff", alphaCutoff);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, colorTex);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            GL30.glBindVertexArray(0);
            program.unbind();
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
