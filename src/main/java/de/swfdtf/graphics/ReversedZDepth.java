package de.swfdtf.graphics;

import org.lwjgl.opengl.ARBClipControl;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL45C;
import org.lwjgl.opengl.GLCapabilities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reversed-Z-Tiefenpuffer mit {@code GL_CLIP_CONTROL(GL_LOWER_LEFT, GL_ZERO_TO_ONE)} und
 * {@code GL_DEPTH_COMPONENT32F} ({@code #1625}).
 *
 * <p>Die Projektion bildet {@code near → 1.0} und {@code far → 0.0} (bzw. {@code ∞ → 0.0}) ab; Tiefentest
 * {@code GL_GREATER}, Clear-Wert {@code 0.0}. Weil die Fließkommadichte nahe {@code 0} am größten ist, kompensiert
 * sie die {@code 1/z}-Verteilung der Projektion und liefert nahezu konstante relative Präzision über die gesamte
 * Sichtweite.</p>
 *
 * <p>GL-Zustand wird über die SPI {@link DepthStateBackend} gesetzt ({@link LwjglBackend} für einen echten Kontext
 * mit OpenGL 4.5 oder {@code ARB_clip_control}, {@link RecordingBackend} headless). {@link DepthBuffer} ist eine
 * CPU-Referenz der GPU-Tiefenpipeline (Float-Vertex-Transformation, Perspektivdivision, lineare
 * Screen-Space-Interpolation von {@code z_ndc}, Float- bzw. 24-Bit-Fixkomma-Speicherung), mit der sich Z-Fighting
 * headless zählen lässt.</p>
 */
public final class ReversedZDepth {

    /** {@code GL_LOWER_LEFT}. */
    public static final int GL_LOWER_LEFT = 0x8CA1;
    /** {@code GL_ZERO_TO_ONE}. */
    public static final int GL_ZERO_TO_ONE = 0x935F;
    /** {@code GL_NEGATIVE_ONE_TO_ONE}. */
    public static final int GL_NEGATIVE_ONE_TO_ONE = 0x935E;
    /** {@code GL_GREATER}. */
    public static final int GL_GREATER = 0x0204;
    /** {@code GL_LESS}. */
    public static final int GL_LESS = 0x0201;
    /** Clear-Tiefe für Reversed-Z. */
    public static final float CLEAR_DEPTH = 0.0f;

    private ReversedZDepth() {
    }

    /** SPI für den GL-Tiefenzustand. */
    public interface DepthStateBackend {

        /**
         * Setzt die Clip-Konvention ({@code glClipControl}).
         *
         * @param origin    {@link #GL_LOWER_LEFT}
         * @param depthMode {@link #GL_ZERO_TO_ONE}
         */
        void clipControl(int origin, int depthMode);

        /**
         * Setzt die Tiefenvergleichsfunktion ({@code glDepthFunc}).
         *
         * @param func z. B. {@link #GL_GREATER}
         */
        void depthFunc(int func);

        /**
         * Setzt den Clear-Wert ({@code glClearDepth}).
         *
         * @param depth Clear-Tiefe
         */
        void clearDepth(double depth);
    }

    /**
     * Setzt den vollständigen Reversed-Z-Zustand.
     *
     * @param backend Ziel
     */
    public static void apply(DepthStateBackend backend) {
        backend.clipControl(GL_LOWER_LEFT, GL_ZERO_TO_ONE);
        backend.depthFunc(GL_GREATER);
        backend.clearDepth(CLEAR_DEPTH);
    }

    /**
     * Liefert das Internal-Format des Tiefenpuffers.
     *
     * @return {@link GpuTextureFormat#DEPTH32F}
     */
    public static GpuTextureFormat depthFormat() {
        return GpuTextureFormat.DEPTH32F;
    }

    /** Headless-Backend, das alle Aufrufe protokolliert. */
    public static final class RecordingBackend implements DepthStateBackend {
        private final List<String> calls = new ArrayList<>();

        /**
         * Erzeugt ein leeres Protokoll.
         */
        public RecordingBackend() {
        }

        @Override
        public void clipControl(int origin, int depthMode) {
            calls.add("glClipControl(0x" + Integer.toHexString(origin) + ", 0x" + Integer.toHexString(depthMode) + ")");
        }

        @Override
        public void depthFunc(int func) {
            calls.add("glDepthFunc(0x" + Integer.toHexString(func) + ")");
        }

        @Override
        public void clearDepth(double depth) {
            calls.add("glClearDepth(" + depth + ")");
        }

        /**
         * Liefert die protokollierten Aufrufe.
         *
         * @return unveränderliche Liste
         */
        public List<String> calls() {
            return List.copyOf(calls);
        }
    }

    /** LWJGL-Backend für den aktuellen GL-Kontext (OpenGL 4.5 oder {@code ARB_clip_control}). */
    public static final class LwjglBackend implements DepthStateBackend {

        /**
         * Erzeugt das Backend; ein GL-Kontext muss beim Aufruf der Methoden aktuell sein.
         */
        public LwjglBackend() {
        }

        /**
         * Prüft, ob der aktuelle Kontext {@code glClipControl} unterstützt.
         *
         * @return {@code true} bei OpenGL 4.5 oder {@code ARB_clip_control}
         */
        public static boolean isSupported() {
            GLCapabilities caps = GL.getCapabilities();
            return caps.OpenGL45 || caps.GL_ARB_clip_control;
        }

        @Override
        public void clipControl(int origin, int depthMode) {
            if (GL.getCapabilities().OpenGL45) {
                GL45C.glClipControl(origin, depthMode);
            } else {
                ARBClipControl.glClipControl(origin, depthMode);
            }
        }

        @Override
        public void depthFunc(int func) {
            GL11.glDepthFunc(func);
        }

        @Override
        public void clearDepth(double depth) {
            GL11.glClearDepth(depth);
        }
    }

    /**
     * Reversed-Z-Projektion mit unendlich ferner Far-Plane ({@code z_ndc = near / d}), Spaltenhauptordnung.
     *
     * @param fovYDegrees vertikales Sichtfeld
     * @param aspect      Seitenverhältnis
     * @param near        Near-Plane
     * @return Matrix (16 Floats)
     */
    public static float[] infiniteProjection(double fovYDegrees, double aspect, double near) {
        double f = 1.0 / StrictMath.tan(Math.toRadians(fovYDegrees) * 0.5);
        float[] m = new float[16];
        m[0] = (float) (f / aspect);
        m[5] = (float) f;
        m[11] = -1.0f;
        m[14] = (float) near;
        return m;
    }

    /**
     * Reversed-Z-Projektion mit endlicher Far-Plane (Zero-to-One: {@code near → 1}, {@code far → 0}).
     *
     * @param fovYDegrees vertikales Sichtfeld
     * @param aspect      Seitenverhältnis
     * @param near        Near-Plane
     * @param far         Far-Plane
     * @return Matrix (16 Floats, Spaltenhauptordnung)
     */
    public static float[] finiteProjection(double fovYDegrees, double aspect, double near, double far) {
        double f = 1.0 / StrictMath.tan(Math.toRadians(fovYDegrees) * 0.5);
        float[] m = new float[16];
        m[0] = (float) (f / aspect);
        m[5] = (float) f;
        m[10] = (float) (near / (far - near));
        m[11] = -1.0f;
        m[14] = (float) (far * near / (far - near));
        return m;
    }

    /**
     * Klassische OpenGL-Projektion ({@code [-1, 1]}, {@code near → -1}) als Vergleich.
     *
     * @param fovYDegrees vertikales Sichtfeld
     * @param aspect      Seitenverhältnis
     * @param near        Near-Plane
     * @param far         Far-Plane
     * @return Matrix (16 Floats, Spaltenhauptordnung)
     */
    public static float[] conventionalProjection(double fovYDegrees, double aspect, double near, double far) {
        double f = 1.0 / StrictMath.tan(Math.toRadians(fovYDegrees) * 0.5);
        float[] m = new float[16];
        m[0] = (float) (f / aspect);
        m[5] = (float) f;
        m[10] = (float) ((far + near) / (near - far));
        m[11] = -1.0f;
        m[14] = (float) (2.0 * far * near / (near - far));
        return m;
    }

    /** Speicherung und Vergleich des Tiefenpuffers. */
    public enum DepthMode {
        /** Reversed-Z, {@code GL_ZERO_TO_ONE}, {@code DEPTH_COMPONENT32F}, {@code GL_GREATER}. */
        REVERSED_FLOAT32,
        /** Klassisch, {@code GL_NEGATIVE_ONE_TO_ONE}, {@code DEPTH_COMPONENT32F}, {@code GL_LESS}. */
        CONVENTIONAL_FLOAT32,
        /** Klassisch, {@code GL_NEGATIVE_ONE_TO_ONE}, 24-Bit-Fixkomma, {@code GL_LESS}. */
        CONVENTIONAL_UNORM24
    }

    /**
     * CPU-Referenz eines Tiefenpuffers mit GPU-naher Präzision: Vertex-Transformation in {@code float},
     * Viewport-Abbildung, Pixelzentren bei {@code +0,5}, lineare Interpolation von {@code z_window} in
     * {@code float}, Speicherung als {@code float} bzw. 24-Bit-UNORM.
     */
    public static final class DepthBuffer {
        private final int width;
        private final int height;
        private final DepthMode mode;
        private final float[] depth;
        private final int[] ids;

        /**
         * Erzeugt einen geleerten Tiefenpuffer.
         *
         * @param width  Breite
         * @param height Höhe
         * @param mode   Tiefenmodus
         */
        public DepthBuffer(int width, int height, DepthMode mode) {
            this.width = width;
            this.height = height;
            this.mode = mode;
            this.depth = new float[width * height];
            this.ids = new int[width * height];
            clear();
        }

        /**
         * Leert Tiefe ({@code 0.0} bei Reversed-Z, sonst {@code 1.0}) und Objekt-IDs ({@code 0}).
         */
        public void clear() {
            Arrays.fill(depth, mode == DepthMode.REVERSED_FLOAT32 ? 0.0f : 1.0f);
            Arrays.fill(ids, 0);
        }

        /**
         * Rasterisiert ein Dreieck (Weltkoordinaten) mit Tiefentest und schreibt bei Erfolg die Objekt-ID.
         *
         * @param viewProj View-Projektionsmatrix (Spaltenhauptordnung)
         * @param a        Ecke A {@code {x, y, z}}
         * @param b        Ecke B
         * @param c        Ecke C
         * @param id       Objekt-ID (&gt; 0)
         */
        public void drawTriangle(float[] viewProj, float[] a, float[] b, float[] c, int id) {
            float[] sa = toWindow(viewProj, a);
            float[] sb = toWindow(viewProj, b);
            float[] sc = toWindow(viewProj, c);
            float area = edge(sa[0], sa[1], sb[0], sb[1], sc[0], sc[1]);
            if (area == 0.0f) {
                return;
            }
            int x0 = Math.max(0, (int) Math.floor(Math.min(sa[0], Math.min(sb[0], sc[0]))));
            int x1 = Math.min(width - 1, (int) Math.ceil(Math.max(sa[0], Math.max(sb[0], sc[0]))));
            int y0 = Math.max(0, (int) Math.floor(Math.min(sa[1], Math.min(sb[1], sc[1]))));
            int y1 = Math.min(height - 1, (int) Math.ceil(Math.max(sa[1], Math.max(sb[1], sc[1]))));
            for (int y = y0; y <= y1; y++) {
                float fy = y + 0.5f;
                for (int x = x0; x <= x1; x++) {
                    float fx = x + 0.5f;
                    float w0 = edge(sb[0], sb[1], sc[0], sc[1], fx, fy) / area;
                    float w1 = edge(sc[0], sc[1], sa[0], sa[1], fx, fy) / area;
                    float w2 = edge(sa[0], sa[1], sb[0], sb[1], fx, fy) / area;
                    if (w0 < 0.0f || w1 < 0.0f || w2 < 0.0f) {
                        continue;
                    }
                    float z = w0 * sa[2] + w1 * sb[2] + w2 * sc[2];
                    if (z < 0.0f || z > 1.0f) {
                        continue;
                    }
                    float stored = quantize(z);
                    int idx = y * width + x;
                    boolean pass = mode == DepthMode.REVERSED_FLOAT32 ? stored > depth[idx] : stored < depth[idx];
                    if (pass) {
                        depth[idx] = stored;
                        ids[idx] = id;
                    }
                }
            }
        }

        private float quantize(float z) {
            if (mode != DepthMode.CONVENTIONAL_UNORM24) {
                return z;
            }
            double max = (1 << 24) - 1;
            return (float) (Math.round(z * max) / max);
        }

        private float[] toWindow(float[] m, float[] p) {
            float cx = m[0] * p[0] + m[4] * p[1] + m[8] * p[2] + m[12];
            float cy = m[1] * p[0] + m[5] * p[1] + m[9] * p[2] + m[13];
            float cz = m[2] * p[0] + m[6] * p[1] + m[10] * p[2] + m[14];
            float cw = m[3] * p[0] + m[7] * p[1] + m[11] * p[2] + m[15];
            float nx = cx / cw;
            float ny = cy / cw;
            float nz = cz / cw;
            float wz = mode == DepthMode.REVERSED_FLOAT32 ? nz : nz * 0.5f + 0.5f;
            return new float[]{(nx * 0.5f + 0.5f) * width, (ny * 0.5f + 0.5f) * height, wz};
        }

        private static float edge(float ax, float ay, float bx, float by, float px, float py) {
            return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
        }

        /**
         * Liefert die Objekt-ID eines Pixels.
         *
         * @param x Spalte
         * @param y Zeile
         * @return ID oder {@code 0}
         */
        public int id(int x, int y) {
            return ids[y * width + x];
        }

        /**
         * Liefert den gespeicherten Tiefenwert eines Pixels.
         *
         * @param x Spalte
         * @param y Zeile
         * @return Tiefe
         */
        public float depth(int x, int y) {
            return depth[y * width + x];
        }

        /**
         * Liefert die Breite.
         *
         * @return Pixel
         */
        public int width() {
            return width;
        }

        /**
         * Liefert die Höhe.
         *
         * @return Pixel
         */
        public int height() {
            return height;
        }
    }

    /**
     * Multipliziert zwei Spaltenhauptordnungs-Matrizen in {@code float} ({@code a · b}).
     *
     * @param a linke Matrix
     * @param b rechte Matrix
     * @return Produkt
     */
    public static float[] multiply(float[] a, float[] b) {
        float[] r = new float[16];
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                float s = 0.0f;
                for (int k = 0; k < 4; k++) {
                    s += a[k * 4 + row] * b[col * 4 + k];
                }
                r[col * 4 + row] = s;
            }
        }
        return r;
    }
}
