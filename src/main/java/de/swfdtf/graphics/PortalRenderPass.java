package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.List;

/**
 * Rekursives Portal- und Spiegel-Rendering per Stencil ({@code #1530}), auf den Zuständen von
 * {@link PortalStencilPass}. Ein Portal ist das Rechteck {@code [-halfW, halfW] x [-halfH, halfH]} in seiner
 * lokalen xy-Ebene, Vorderseite {@code +z}. Zeigt ein Portal auf sich selbst, ist es ein Spiegel. Die Rekursion
 * endet bei {@code maxDepth}; je Frame entstehen keine GL-Objekte. Das Ziel braucht Tiefen- und Stencilpuffer.
 */
public final class PortalRenderPass implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            uniform mat4 uMvp;
            uniform bool uFar;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)) * 2.0 - 1.0;
                gl_Position = uMvp * vec4(c, 0.0, 1.0);
                if (uFar) {
                    gl_Position.z = gl_Position.w;
                }
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(0.0);
            }
            """;

    /**
     * Ein Portal.
     *
     * @param transform Welt aus lokal (ohne Skalierung)
     * @param halfW     halbe Breite
     * @param halfH     halbe Höhe
     * @param linked    Index des Ausgangsportals (eigener Index = Spiegel)
     */
    public record Portal(Matrix4f transform, float halfW, float halfH, int linked) {
    }

    /** Zeichnet die Szene einer Rekursionsstufe. */
    @FunctionalInterface
    public interface Scene {
        /**
         * Zeichnet mit aktivem Stencil- und Tiefentest (Zustände nicht ändern).
         *
         * @param viewProjection Kameramatrix der Stufe
         * @param depth          Rekursionsstufe
         */
        void draw(Matrix4f viewProjection, int depth);
    }

    private final ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private int sectorsDrawn;
    private int deepest;

    /** Erzeugt den Pass (GL-Kontext erforderlich). */
    public PortalRenderPass() {
    }

    /**
     * Rendert die Szene mit Portalen; Farbe, Tiefe und Stencil müssen geleert sein.
     *
     * @param view     Kamera-View
     * @param proj     Projektion
     * @param portals  Portale
     * @param maxDepth größte Rekursionstiefe ({@code 0..16})
     * @param scene    Szene
     */
    public void render(Matrix4f view, Matrix4f proj, List<Portal> portals, int maxDepth, Scene scene) {
        if (maxDepth < 0 || maxDepth > 16) {
            throw new IllegalArgumentException("maxDepth muss in 0..16 liegen");
        }
        sectorsDrawn = 0;
        deepest = 0;
        GL11.glDisable(GL11.GL_CULL_FACE);
        sector(view, proj, proj, portals, maxDepth, 0, -1, scene);
        PortalStencilPass.reset();
    }

    private void sector(Matrix4f view, Matrix4f baseProj, Matrix4f proj, List<Portal> portals, int maxDepth,
                        int depth, int exit, Scene scene) {
        sectorsDrawn++;
        deepest = Math.max(deepest, depth);
        Matrix4f viewProj = new Matrix4f(proj).mul(view);
        Vector3f camera = new Matrix4f(view).invert().getTranslation(new Vector3f());
        List<PortalStencilPass.Step> steps = PortalStencilPass.steps(depth);
        for (int i = 0; depth < maxDepth && i < portals.size(); i++) {
            Portal portal = portals.get(i);
            Vector3f normal = portal.transform().transformDirection(new Vector3f(0, 0, 1));
            Vector3f center = portal.transform().getTranslation(new Vector3f());
            if (i == exit || new Vector3f(camera).sub(center).dot(normal) <= 0) {
                continue;
            }
            Matrix4f quad = new Matrix4f(viewProj).mul(portal.transform()).scale(portal.halfW(), portal.halfH(), 1);
            PortalStencilPass.apply(steps.get(0));
            quad(quad, false);
            PortalStencilPass.apply(steps.get(1));
            quad(quad, true);
            Portal out = portals.get(portal.linked());
            boolean mirror = portal.linked() == i;
            Matrix4f inner = new Matrix4f(view).mul(portal.transform());
            if (mirror) {
                inner.scale(1, 1, -1);
            } else {
                inner.rotateY((float) Math.PI);
            }
            inner.mul(new Matrix4f(out.transform()).invert());
            sector(inner, baseProj, oblique(baseProj, inner, out.transform()), portals, maxDepth, depth + 1,
                    portal.linked(), scene);
            PortalStencilPass.apply(steps.get(3));
            quad(quad, false);
        }
        PortalStencilPass.apply(new PortalStencilPass.Step(PortalStencilPass.Phase.DRAW_SECTOR, true, true,
                GL11.GL_LESS, depth, GL11.GL_KEEP));
        scene.draw(viewProj, depth);
    }

    /** Ersetzt die Nahebene durch die Portalebene, damit nichts zwischen Kamera und Ausgang erscheint. */
    private static Matrix4f oblique(Matrix4f proj, Matrix4f view, Matrix4f exit) {
        Vector3f point = new Matrix4f(view).mul(exit).getTranslation(new Vector3f());
        Vector3f normal = new Matrix4f(view).mul(exit).transformDirection(new Vector3f(0, 0, 1)).normalize();
        if (normal.dot(point) < 0) {
            normal.negate();
        }
        Vector4f plane = new Vector4f(normal, -normal.dot(point));
        Vector4f q = new Matrix4f(proj).invert()
                .transform(new Vector4f(Math.signum(plane.x), Math.signum(plane.y), 1, 1));
        Vector4f c = new Vector4f(plane).mul(2 / plane.dot(q));
        Matrix4f result = new Matrix4f(proj);
        result.m02(c.x - result.m03());
        result.m12(c.y - result.m13());
        result.m22(c.z - result.m23());
        result.m32(c.w - result.m33());
        return result;
    }

    private void quad(Matrix4f mvp, boolean far) {
        program.bind();
        program.setUniformMat4("uMvp", mvp);
        program.setUniformInt("uFar", far ? 1 : 0);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL30.glBindVertexArray(0);
        program.unbind();
    }

    /**
     * Zahl der im letzten Frame gezeichneten Sektoren.
     *
     * @return Anzahl
     */
    public int sectorsDrawn() {
        return sectorsDrawn;
    }

    /**
     * Größte erreichte Tiefe im letzten Frame.
     *
     * @return Tiefe
     */
    public int deepestLevel() {
        return deepest;
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
    }
}
