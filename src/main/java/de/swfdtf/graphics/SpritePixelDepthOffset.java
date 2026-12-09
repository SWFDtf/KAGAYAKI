package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

/**
 * 2.5D-Pixel-Depth-Offset (PDO) für Sprite-Billboards in 3D-Geometrie ({@code #1632}).
 *
 * <p>Ein Billboard besitzt eine einzige Tiefe; damit könnte eine 2D-Figur nie „in“ 3D-Gras, Wasser oder hinter
 * Säulen versinken. PDO löst das, indem eine zweite Textur je Sprite-Fragment einen Tiefen-Offset
 * {@code o ∈ [0, 1]} liefert. Die View-Tiefe des Fragments ist {@code z = z0 + o·maxOffset} (weg von der Kamera),
 * und der Fragment-Shader schreibt deren Fenstertiefe {@code f/(f−n)·(1 − n/z)} nach {@code gl_FragDepth}. Der
 * normale Tiefentest gegen die 3D-Szene (z. B. die Wasseroberfläche als Depth-Maske) schneidet die Füße dadurch
 * pixelgenau ab.</p>
 *
 * <p>Die statischen Funktionen sind die CPU-Referenz des Shaders ({@link #FRAGMENT_SHADER_GLSL}); {@link GlPass}
 * zeichnet das Billboard auf der GPU.</p>
 */
public final class SpritePixelDepthOffset {

    /** GLSL-330-Vertex-Shader: Billboard-Quad aus {@code gl_VertexID} (Triangle-Strip), View-Tiefe als {@code w}. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            uniform mat4 uViewProj;
            uniform vec4 uCenter;
            uniform vec4 uRight;
            uniform vec4 uUp;
            out vec2 vUv;
            out float vViewZ;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1) * 2.0 - 1.0, float((gl_VertexID >> 1) & 1) * 2.0 - 1.0);
                vec3 world = uCenter.xyz + uRight.xyz * c.x + uUp.xyz * c.y;
                vUv = vec2(c.x * 0.5 + 0.5, 0.5 - c.y * 0.5);
                gl_Position = uViewProj * vec4(world, 1.0);
                vViewZ = gl_Position.w;
            }
            """;

    /** GLSL-330-Fragment-Shader: Alpha-Test und Tiefen-Offset nach {@code gl_FragDepth}. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uColor;
            uniform sampler2D uOffset;
            uniform float uMaxOffset;
            uniform float uNear;
            uniform float uFar;
            uniform float uAlphaCutoff;
            in vec2 vUv;
            in float vViewZ;
            out vec4 fragColor;
            void main() {
                vec4 color = texture(uColor, vUv);
                if (color.a < uAlphaCutoff) {
                    discard;
                }
                float z = min(vViewZ + texture(uOffset, vUv).r * uMaxOffset, uFar);
                gl_FragDepth = (uFar / (uFar - uNear)) * (1.0 - uNear / z);
                fragColor = color;
            }
            """;

    private SpritePixelDepthOffset() {
    }

    /**
     * Rechnet eine View-Tiefe in die OpenGL-Fenstertiefe ({@code [0, 1]}) einer Perspektivprojektion um.
     *
     * @param viewZ Abstand entlang der Blickachse ({@code > 0})
     * @param near  Near-Ebene
     * @param far   Far-Ebene
     * @return Fenstertiefe
     */
    public static double windowDepth(double viewZ, double near, double far) {
        return far / (far - near) * (1.0 - near / viewZ);
    }

    /**
     * Rechnet eine Fenstertiefe zurück in die View-Tiefe.
     *
     * @param depth Fenstertiefe
     * @param near  Near-Ebene
     * @param far   Far-Ebene
     * @return View-Tiefe
     */
    public static double viewZ(double depth, double near, double far) {
        return near / (1.0 - depth * (far - near) / far);
    }

    /**
     * Berechnet die Fenstertiefe eines Sprite-Fragments mit Offset (CPU-Gegenstück des Fragment-Shaders).
     *
     * @param spriteViewZ View-Tiefe des Billboards ({@code z0})
     * @param offset      Offset-Texel {@code 0..1}
     * @param maxOffset   Offset-Skalierung in Weltmetern (weg von der Kamera)
     * @param near        Near-Ebene
     * @param far         Far-Ebene
     * @return Fenstertiefe für {@code gl_FragDepth}
     */
    public static double fragmentDepth(double spriteViewZ, double offset, double maxOffset, double near,
                                       double far) {
        return windowDepth(Math.min(spriteViewZ + offset * maxOffset, far), near, far);
    }

    /**
     * Entscheidet den Tiefentest {@code GL_LESS}: Das Sprite-Fragment ist sichtbar, wenn es vor der Maske liegt.
     *
     * @param spriteDepth Fenstertiefe des Sprite-Fragments
     * @param maskDepth   Fenstertiefe der 3D-Depth-Maske
     * @return {@code true}, wenn sichtbar
     */
    public static boolean visible(double spriteDepth, double maskDepth) {
        return spriteDepth < maskDepth;
    }

    /** GPU-Ausführung (verlangt einen aktuellen GL-Kontext, Tiefenpuffer am Ziel-FBO und {@code GL_LESS}). */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Zeichnet ein Billboard mit Tiefen-Offset in das aktuell gebundene FBO.
         *
         * @param colorTex     Sprite-Farbtextur ({@code NEAREST} oder {@code LINEAR}, Alpha = Maske)
         * @param offsetTex    Offset-Textur (Kanal {@code R}, {@code 0..1})
         * @param viewProj     View-Projektionsmatrix (16 Floats, column-major)
         * @param center       Quadmitte (Welt)
         * @param halfRight    halbe Breite als Weltvektor
         * @param halfUp       halbe Höhe als Weltvektor
         * @param maxOffset    Offset-Skalierung in Weltmetern
         * @param near         Near-Ebene der Projektion
         * @param far          Far-Ebene der Projektion
         * @param alphaCutoff  Alpha-Schwelle
         */
        public void draw(int colorTex, int offsetTex, float[] viewProj, float[] center, float[] halfRight,
                         float[] halfUp, float maxOffset, float near, float far, float alphaCutoff) {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LESS);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_BLEND);
            program.bind();
            program.setUniformMat4("uViewProj", viewProj);
            program.setUniformVec4("uCenter", center[0], center[1], center[2], 1f);
            program.setUniformVec4("uRight", halfRight[0], halfRight[1], halfRight[2], 0f);
            program.setUniformVec4("uUp", halfUp[0], halfUp[1], halfUp[2], 0f);
            program.setUniformInt("uColor", 0);
            program.setUniformInt("uOffset", 1);
            program.setUniformFloat("uMaxOffset", maxOffset);
            program.setUniformFloat("uNear", near);
            program.setUniformFloat("uFar", far);
            program.setUniformFloat("uAlphaCutoff", alphaCutoff);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, colorTex);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, offsetTex);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            GL30.glBindVertexArray(0);
            program.unbind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
