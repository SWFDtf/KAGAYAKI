package de.swfdtf.ui;

import de.swfdtf.graphics.Camera3D;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.util.Objects;
import java.util.Optional;

/**
 * Ein {@link UiNode}-Screen auf einer ebenen Fläche in der 3D-Welt, etwa Monitor oder Buchseite ({@code #1918}).
 * Der Screen wird in ein eigenes Offscreen-Ziel gezeichnet und als Textur auf ein Rechteck gelegt; Mausereignisse
 * laufen als Sehstrahl gegen dieselbe Fläche und kommen als Screen-Koordinaten an.
 *
 * <p>Die Fläche liegt lokal in der XY-Ebene um den Ursprung, Vorderseite {@code +Z}; die Modellmatrix stellt sie in die
 * Welt. Die Rückseite ist weder sichtbar noch anklickbar. Ob andere Geometrie davor liegt, prüft die Klasse nicht.</p>
 */
public final class DiegeticSurfaceUiProjector implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            uniform mat4 uMvp;
            uniform vec2 uSize;
            out vec2 vUv;
            void main() {
                vUv = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                gl_Position = uMvp * vec4((vUv - 0.5) * uSize, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uScreen;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uScreen, vUv);
            }
            """;

    private final UiNode screen;
    private final int pixelWidth;
    private final int pixelHeight;
    private final float worldWidth;
    private final float worldHeight;
    private final Matrix4f model = new Matrix4f();
    private RenderPipeline2D pipeline;
    private ShaderProgram program;
    private int vao;

    /**
     * Legt die Fläche an und setzt das Layout des Screens.
     *
     * @param screen      Wurzel des Screens
     * @param pixelWidth  Auflösung des Screens
     * @param pixelHeight Auflösung des Screens
     * @param worldWidth  Breite der Fläche in Welteinheiten
     * @param worldHeight Höhe der Fläche in Welteinheiten
     */
    public DiegeticSurfaceUiProjector(UiNode screen, int pixelWidth, int pixelHeight, float worldWidth,
            float worldHeight) {
        this.screen = Objects.requireNonNull(screen, "screen");
        if (pixelWidth <= 0 || pixelHeight <= 0 || worldWidth <= 0.0f || worldHeight <= 0.0f) {
            throw new IllegalArgumentException("Größen müssen positiv sein");
        }
        this.pixelWidth = pixelWidth;
        this.pixelHeight = pixelHeight;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        screen.layout(new Rect2f(0.0f, 0.0f, pixelWidth, pixelHeight));
    }

    /**
     * Stellt die Fläche in die Welt.
     *
     * @param transform Modellmatrix (wird kopiert)
     * @return {@code this}
     */
    public DiegeticSurfaceUiProjector setTransform(Matrix4f transform) {
        model.set(transform);
        return this;
    }

    /**
     * Trifft der Sehstrahl die Vorderseite?
     *
     * @param ray Weltstrahl
     * @return Treffpunkt in Screen-Pixeln von oben links
     */
    public Optional<Vec2f> hit(Camera3D.Ray3D ray) {
        Matrix4f inverse = new Matrix4f(model).invert();
        Vector3f origin = inverse.transformPosition(new Vector3f(ray.origin()));
        Vector3f direction = inverse.transformDirection(new Vector3f(ray.direction()));
        if (direction.z >= 0.0f || origin.z <= 0.0f) {
            return Optional.empty();
        }
        float t = -origin.z / direction.z;
        float u = (origin.x + t * direction.x) / worldWidth + 0.5f;
        float v = 0.5f - (origin.y + t * direction.y) / worldHeight;
        return u < 0.0f || u > 1.0f || v < 0.0f || v > 1.0f ? Optional.empty()
                : Optional.of(new Vec2f(u * pixelWidth, v * pixelHeight));
    }

    /**
     * Mausbewegung; neben der Fläche verliert der Screen den Hover.
     *
     * @param ray Weltstrahl unter dem Cursor
     * @return {@code true}, wenn die Fläche getroffen ist
     */
    public boolean mouseMove(Camera3D.Ray3D ray) {
        Optional<Vec2f> point = hit(ray);
        point.ifPresentOrElse(p -> screen.dispatchMouseMove(p.x(), p.y()), () -> screen.setHoveredDeep(false));
        return point.isPresent();
    }

    /**
     * Maustaste gedrückt.
     *
     * @param ray    Weltstrahl unter dem Cursor
     * @param button GLFW-Taste
     * @return {@code true}, wenn der Screen das Ereignis verbraucht hat
     */
    public boolean mouseDown(Camera3D.Ray3D ray, int button) {
        return hit(ray).map(p -> screen.dispatchMouseDown(p.x(), p.y(), button)).orElse(false);
    }

    /**
     * Maustaste losgelassen; neben der Fläche wird außerhalb des Screens losgelassen, ein Klick entsteht so nicht.
     *
     * @param ray    Weltstrahl unter dem Cursor
     * @param button GLFW-Taste
     * @return {@code true}, wenn der Screen das Ereignis verbraucht hat
     */
    public boolean mouseUp(Camera3D.Ray3D ray, int button) {
        Vec2f p = hit(ray).orElse(new Vec2f(-1.0f, -1.0f));
        return screen.dispatchMouseUp(p.x(), p.y(), button);
    }

    /**
     * Zeichnet den Screen in sein Offscreen-Ziel; verlangt einen aktuellen GL-Kontext.
     *
     * @param fonts    Schriften (darf {@code null} sein)
     * @param textures Texturen (darf {@code null} sein)
     * @param seconds  Uhr
     */
    public void renderScreen(FontManager fonts, TextureManager textures, double seconds) {
        RenderPipeline2D.flushPendingQuads();
        if (pipeline == null) {
            pipeline = new RenderPipeline2D();
            pipeline.init(pixelWidth, pixelHeight);
            program = new ShaderProgram(VERTEX, FRAGMENT);
            vao = GL30.glGenVertexArrays();
        }
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        pipeline.beginFrame(pixelWidth, pixelHeight);
        screen.render(pipeline, fonts, textures, seconds);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
        GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
    }

    /**
     * Legt das zuletzt gezeichnete Bild als Fläche in das Ziel; Tiefentest bleibt wie eingestellt.
     *
     * @param camera Kamera
     * @param target Ziel-Framebuffer
     * @param width  Breite des Ziels
     * @param height Höhe des Ziels
     */
    public void draw(Camera3D camera, int target, int width, int height) {
        RenderPipeline2D.flushPendingQuads();
        if (pipeline == null) {
            return;
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
        GL11.glViewport(0, 0, width, height);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        program.bind();
        program.setUniformMat4("uMvp", camera.getProjectionMatrix((float) width / height)
                .mul(camera.getViewMatrix(), new Matrix4f()).mul(model));
        program.setUniformVec2("uSize", worldWidth, worldHeight);
        program.setUniformInt("uScreen", 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, pipeline.getOffscreenFramebuffer().getTextureId());
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL30.glBindVertexArray(0);
        program.unbind();
    }

    @Override
    public void close() {
        if (pipeline != null) {
            pipeline.dispose();
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
            pipeline = null;
        }
    }
}
