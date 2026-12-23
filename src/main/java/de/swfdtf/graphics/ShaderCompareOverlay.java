package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Objects;
import java.util.function.ToIntFunction;

/**
 * Split-Screen-Vergleich zweier Render-Graph-Pässe mit ziehbarer Trennlinie ({@code #1499}).
 *
 * <p>Spalten links der Trennspalte zeigen Pass A, ab der Trennspalte Pass B, Texel für Texel.</p>
 */
public final class ShaderCompareOverlay implements AutoCloseable {

    private static final float GRAB_RADIUS = 6f;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uA;
            uniform sampler2D uB;
            uniform int uSplit;
            uniform int uLine;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                if (uLine > 0 && p.x >= uSplit - uLine / 2 && p.x < uSplit - uLine / 2 + uLine) {
                    fragColor = vec4(1.0);
                } else {
                    fragColor = p.x < uSplit ? texelFetch(uA, p, 0) : texelFetch(uB, p, 0);
                }
            }
            """;

    private float divider = 0.5f;
    private boolean dragging;
    private String passA;
    private String passB;
    private int program;
    private int vao;

    /**
     * Erzeugt das Overlay.
     *
     * @param passA Pass links
     * @param passB Pass rechts
     */
    public ShaderCompareOverlay(String passA, String passB) {
        select(passA, passB);
    }

    /**
     * Wählt die verglichenen Pässe.
     *
     * @param left  Pass links
     * @param right Pass rechts
     */
    public void select(String left, String right) {
        this.passA = Objects.requireNonNull(left, "left");
        this.passB = Objects.requireNonNull(right, "right");
    }

    /**
     * Beginnt das Ziehen, wenn die Maus nahe der Trennlinie ist.
     *
     * @param mouseX        Maus-X im Viewport
     * @param viewportWidth Viewport-Breite
     * @return {@code true}, wenn gezogen wird
     */
    public boolean press(float mouseX, int viewportWidth) {
        dragging = Math.abs(mouseX - splitColumn(viewportWidth)) <= GRAB_RADIUS;
        return dragging;
    }

    /**
     * Zieht die Trennlinie.
     *
     * @param mouseX        Maus-X im Viewport
     * @param viewportWidth Viewport-Breite
     */
    public void drag(float mouseX, int viewportWidth) {
        if (dragging && viewportWidth > 0) {
            divider = Math.max(0f, Math.min(1f, mouseX / viewportWidth));
        }
    }

    /** Beendet das Ziehen. */
    public void release() {
        dragging = false;
    }

    /**
     * Erste Spalte von Pass B.
     *
     * @param viewportWidth Viewport-Breite
     * @return Spalte in {@code 0..viewportWidth}
     */
    public int splitColumn(int viewportWidth) {
        return Math.round(divider * viewportWidth);
    }

    /**
     * Zeichnet den Vergleich.
     *
     * @param passOutput liefert zum Pass-Namen die Ausgabetextur in Viewport-Größe
     * @param targetFbo  Ziel-Framebuffer
     * @param width      Viewport-Breite
     * @param height     Viewport-Höhe
     * @param lineWidth  Breite der sichtbaren Trennlinie in Pixeln ({@code 0} = keine)
     */
    public void render(ToIntFunction<String> passOutput, int targetFbo, int width, int height, int lineWidth) {
        if (program == 0) {
            program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
            vao = GL30.glGenVertexArrays();
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uA"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uB"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSplit"), splitColumn(width));
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uLine"), lineWidth);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, passOutput.applyAsInt(passB));
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, passOutput.applyAsInt(passA));
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            GL30.glDeleteVertexArrays(vao);
            program = 0;
        }
    }
}
