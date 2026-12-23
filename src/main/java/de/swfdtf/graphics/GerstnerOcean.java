package de.swfdtf.graphics;

import org.lwjgl.opengl.GL20;

import java.util.List;

/**
 * Überlagerte Gerstner-Wellen mit identischer Formel auf CPU und im Vertex-Shader sowie Schaummaske über die
 * Jacobi-Determinante der Horizontalverschiebung ({@code #1727}).
 */
public final class GerstnerOcean {

    /**
     * Eine gerichtete Welle.
     *
     * @param dirX Richtung x
     * @param dirZ Richtung z
     * @param amplitude Amplitude
     * @param wavelength Wellenlänge
     * @param steepness Anteil Q der Horizontalverschiebung
     */
    public record Wave(double dirX, double dirZ, double amplitude, double wavelength, double steepness) {
    }

    /** Höchstzahl Wellen. */
    public static final int MAX_WAVES = 8;

    /** Vertex-Shader: Eingang Gitterpunkt (x, z), Ausgänge {@code vWorld} und {@code vFoam}. */
    public static final String VERTEX_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aGrid;
            uniform vec4 uWaveA[8];
            uniform vec2 uWaveB[8];
            uniform int uCount;
            uniform mat4 uViewProjection;
            out vec3 vWorld;
            out float vFoam;
            void main() {
                vec3 p = vec3(aGrid.x, 0.0, aGrid.y);
                float jxx = 1.0, jzz = 1.0, jxz = 0.0;
                for (int i = 0; i < uCount; ++i) {
                    vec2 d = uWaveA[i].xy;
                    float a = uWaveA[i].z;
                    float k = uWaveA[i].w;
                    float q = uWaveB[i].x;
                    float theta = k * dot(d, aGrid) + uWaveB[i].y;
                    float s = sin(theta), c = cos(theta);
                    p += vec3(q * a * d.x * c, a * s, q * a * d.y * c);
                    float w = q * a * k * s;
                    jxx -= w * d.x * d.x;
                    jzz -= w * d.y * d.y;
                    jxz -= w * d.x * d.y;
                }
                vWorld = p;
                vFoam = clamp(-(jxx * jzz - jxz * jxz) * 4.0, 0.0, 1.0);
                gl_Position = uViewProjection * vec4(p, 1.0);
            }
            """;

    private final List<Wave> waves;

    /**
     * Erzeugt das Wellenfeld.
     *
     * @param waves 1 bis 8 Wellen
     */
    public GerstnerOcean(List<Wave> waves) {
        if (waves.isEmpty() || waves.size() > MAX_WAVES) {
            throw new IllegalArgumentException("1 bis " + MAX_WAVES + " Wellen");
        }
        this.waves = waves.stream().map(w -> {
            double len = Math.hypot(w.dirX(), w.dirZ());
            return new Wave(w.dirX() / len, w.dirZ() / len, w.amplitude(), w.wavelength(), w.steepness());
        }).toList();
    }

    private static double wavenumber(Wave w) {
        return 2 * Math.PI / w.wavelength();
    }

    private static double phase(Wave w, double time) {
        return -((Math.sqrt(9.81 * wavenumber(w)) * time) % (2 * Math.PI));
    }

    /** {x, y, z, dX/dx0, dZ/dz0, dX/dz0} für den Gitterpunkt (x0, z0). */
    private double[] evaluate(double x0, double z0, double time) {
        double[] r = {x0, 0, z0, 1, 1, 0};
        for (Wave w : waves) {
            double k = wavenumber(w);
            double theta = k * (w.dirX() * x0 + w.dirZ() * z0) + phase(w, time);
            double qa = w.steepness() * w.amplitude();
            double c = Math.cos(theta);
            double s = Math.sin(theta);
            r[0] += qa * w.dirX() * c;
            r[1] += w.amplitude() * s;
            r[2] += qa * w.dirZ() * c;
            r[3] -= qa * k * s * w.dirX() * w.dirX();
            r[4] -= qa * k * s * w.dirZ() * w.dirZ();
            r[5] -= qa * k * s * w.dirX() * w.dirZ();
        }
        return r;
    }

    /**
     * Wasserhöhe an einem Weltpunkt: kehrt die Horizontalverschiebung per Newton-Verfahren um. Eindeutig, solange
     * die Wellen nicht überschlagen (Summe aus {@code Q·A·k} kleiner 1).
     *
     * @param x Weltposition x
     * @param z Weltposition z
     * @param time Zeit
     * @return Höhe
     */
    public double sampleWaveHeight(double x, double z, double time) {
        double x0 = x;
        double z0 = z;
        double[] r = evaluate(x0, z0, time);
        for (int i = 0; i < 32 && Math.abs(r[0] - x) + Math.abs(r[2] - z) > 1e-9; i++) {
            double det = r[3] * r[4] - r[5] * r[5];
            if (Math.abs(det) < 1e-6) {
                break;
            }
            double ex = r[0] - x;
            double ez = r[2] - z;
            x0 -= (r[4] * ex - r[5] * ez) / det;
            z0 -= (r[3] * ez - r[5] * ex) / det;
            r = evaluate(x0, z0, time);
        }
        return r[1];
    }

    /**
     * Jacobi-Determinante am Gitterpunkt; negativ = Wellenkamm überschlägt (Schaum).
     *
     * @param x0 Gitterpunkt x
     * @param z0 Gitterpunkt z
     * @param time Zeit
     * @return Determinante
     */
    public double jacobian(double x0, double z0, double time) {
        double[] r = evaluate(x0, z0, time);
        return r[3] * r[4] - r[5] * r[5];
    }

    /**
     * Setzt die Wellen-Uniforms des gebundenen Programms aus {@link #VERTEX_GLSL}.
     *
     * @param program Programm
     * @param time Zeit
     */
    public void apply(int program, double time) {
        for (int i = 0; i < waves.size(); i++) {
            Wave w = waves.get(i);
            GL20.glUniform4f(GL20.glGetUniformLocation(program, "uWaveA[" + i + "]"), (float) w.dirX(),
                    (float) w.dirZ(), (float) w.amplitude(), (float) wavenumber(w));
            GL20.glUniform2f(GL20.glGetUniformLocation(program, "uWaveB[" + i + "]"), (float) w.steepness(),
                    (float) phase(w, time));
        }
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uCount"), waves.size());
    }
}
