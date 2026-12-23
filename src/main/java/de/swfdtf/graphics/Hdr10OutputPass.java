package de.swfdtf.graphics;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

/**
 * Ausgabe-Pass für 10-Bit-Monitore ({@code #1544}): Rec.2020 mit PQ-Kennlinie (SMPTE ST 2084), sonst sRGB8.
 *
 * <p>Eingang ist linear in Rec.709-Primärfarben, {@code 1.0} entspricht Papierweiß. Der Pass rechnet nur das Signal;
 * OpenGL auf macOS kann dem Display den Rec.2020-PQ-Farbraum nicht anzeigen, eine echte HDR-Ausgabe braucht
 * ein Backend mit HDR-Swapchain.</p>
 */
public final class Hdr10OutputPass {

    /** Papierweiß in cd/m² nach ITU-R BT.2408. */
    public static final double PAPER_WHITE_NITS = 203.0;

    private static final double M1 = 2610.0 / 16384.0;
    private static final double M2 = 2523.0 / 4096.0 * 128.0;
    private static final double C1 = 3424.0 / 4096.0;
    private static final double C2 = 2413.0 / 4096.0 * 32.0;
    private static final double C3 = 2392.0 / 4096.0 * 32.0;

    /** Fragment-Shader beider Ausgabearten. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform int uHdr;
            out vec4 fragColor;
            void main() {
                vec3 c = max(texelFetch(uSource, ivec2(gl_FragCoord.xy), 0).rgb, vec3(0.0));
                if (uHdr == 1) {
                    vec3 r = vec3(dot(c, vec3(0.627404, 0.329283, 0.043313)),
                            dot(c, vec3(0.069097, 0.919540, 0.011362)),
                            dot(c, vec3(0.016391, 0.088013, 0.895595)));
                    vec3 y = pow(clamp(r * 203.0 / 10000.0, 0.0, 1.0), vec3(0.1593017578125));
                    fragColor = vec4(pow((0.8359375 + 18.8515625 * y) / (1.0 + 18.6875 * y), vec3(78.84375)), 1.0);
                } else {
                    vec3 s = min(c, vec3(1.0));
                    fragColor = vec4(mix(s * 12.92, 1.055 * pow(s, vec3(1.0 / 2.4)) - 0.055,
                            step(vec3(0.0031308), s)), 1.0);
                }
            }
            """;

    /** Ausgabeart. */
    public enum Mode {
        /** 8 Bit sRGB. */
        SDR_SRGB8,
        /** 10 Bit Rec.2020 PQ. */
        HDR10_PQ
    }

    /**
     * Rechteck und Farbtiefe eines Monitors.
     *
     * @param x            linke Kante im virtuellen Desktop
     * @param y            obere Kante
     * @param width        Breite
     * @param height       Höhe
     * @param bitsPerChannel Bits je Farbkanal
     */
    public record Display(int x, int y, int width, int height, int bitsPerChannel) {
    }

    private boolean sdrFallback;
    private Display display;

    /** Beginnt im SDR-Modus, bis ein Monitor gemeldet wurde. */
    public Hdr10OutputPass() {
    }

    /**
     * Erzwingt sRGB8 unabhängig vom Monitor.
     *
     * @param forced erzwungener Rückfall
     */
    public void setSdrFallback(boolean forced) {
        this.sdrFallback = forced;
    }

    /**
     * Meldet den Monitor unter dem Fenster (nach jedem Verschieben aufrufen).
     *
     * @param current Monitor oder {@code null}
     * @return Ausgabeart ab jetzt
     */
    public Mode onDisplayChanged(Display current) {
        this.display = current;
        return mode();
    }

    /**
     * Liefert die Ausgabeart.
     *
     * @return {@code HDR10_PQ} nur auf Monitoren ab 10 Bit ohne erzwungenen Rückfall
     */
    public Mode mode() {
        return !sdrFallback && display != null && display.bitsPerChannel() >= 10 ? Mode.HDR10_PQ : Mode.SDR_SRGB8;
    }

    /**
     * Wählt den Monitor mit der größten Überdeckung des Fensters.
     *
     * @param displays Monitore
     * @param x        Fenster X
     * @param y        Fenster Y
     * @param width    Fensterbreite
     * @param height   Fensterhöhe
     * @return Monitor oder {@code null} ohne Überdeckung
     */
    public static Display displayFor(java.util.List<Display> displays, int x, int y, int width, int height) {
        Display best = null;
        long bestArea = 0;
        for (Display d : displays) {
            long w = Math.max(0, Math.min(x + width, d.x() + d.width()) - Math.max(x, d.x()));
            long h = Math.max(0, Math.min(y + height, d.y() + d.height()) - Math.max(y, d.y()));
            if (w * h > bestArea) {
                bestArea = w * h;
                best = d;
            }
        }
        return best;
    }

    /**
     * Fragt GLFW nach dem Monitor unter einem Fenster (nur Haupt-Thread, GLFW initialisiert).
     *
     * @param window GLFW-Fenster
     * @return Monitor oder {@code null}
     */
    public static Display probe(long window) {
        java.util.List<Display> displays = new java.util.ArrayList<>();
        PointerBuffer monitors = GLFW.glfwGetMonitors();
        for (int i = 0; monitors != null && i < monitors.limit(); i++) {
            int[] x = new int[1];
            int[] y = new int[1];
            GLFW.glfwGetMonitorPos(monitors.get(i), x, y);
            GLFWVidMode video = GLFW.glfwGetVideoMode(monitors.get(i));
            if (video != null) {
                displays.add(new Display(x[0], y[0], video.width(), video.height(), video.redBits()));
            }
        }
        int[] x = new int[1];
        int[] y = new int[1];
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetWindowPos(window, x, y);
        GLFW.glfwGetWindowSize(window, w, h);
        return displayFor(displays, x[0], y[0], w[0], h[0]);
    }

    /**
     * PQ-Kodierung nach ST 2084.
     *
     * @param nits Leuchtdichte {@code 0..10000}
     * @return Signal {@code 0..1}
     */
    public static double pqEncode(double nits) {
        double y = Math.pow(Math.max(0.0, Math.min(1.0, nits / 10000.0)), M1);
        return Math.pow((C1 + C2 * y) / (1.0 + C3 * y), M2);
    }

    /**
     * CPU-Referenz eines Pixels.
     *
     * @param mode   Ausgabeart
     * @param linear lineares Rec.709-RGB
     * @return Signalwerte
     */
    public static double[] encode(Mode mode, float[] linear) {
        double r = Math.max(0.0, linear[0]);
        double g = Math.max(0.0, linear[1]);
        double b = Math.max(0.0, linear[2]);
        if (mode == Mode.HDR10_PQ) {
            return new double[]{pqEncode((0.627404 * r + 0.329283 * g + 0.043313 * b) * PAPER_WHITE_NITS),
                pqEncode((0.069097 * r + 0.919540 * g + 0.011362 * b) * PAPER_WHITE_NITS),
                pqEncode((0.016391 * r + 0.088013 * g + 0.895595 * b) * PAPER_WHITE_NITS)};
        }
        return new double[]{srgb(r), srgb(g), srgb(b)};
    }

    private static double srgb(double v) {
        double c = Math.min(1.0, v);
        return c <= 0.0031308 ? c * 12.92 : 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055;
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert die Ausgabe.
         *
         * @param sourceTexture lineare Quelle
         * @param mode          Ausgabeart
         * @param targetFbo     Ziel
         * @param width         Breite
         * @param height        Höhe
         */
        public void render(int sourceTexture, Mode mode, int targetFbo, int width, int height) {
            pass.begin(targetFbo, width, height).setUniformInt("uHdr", mode == Mode.HDR10_PQ ? 1 : 0);
            pass.texture(0, "uSource", sourceTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
        }
    }
}
