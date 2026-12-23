package de.swfdtf.core;

import java.util.List;
import java.util.Objects;

/**
 * Ergebnis des Prototyp-Compilers für die engine-eigene Shader-Sprache {@code kshader} ({@code #5602}).
 *
 * <pre>{@code
 * shader Tint {
 *   param float strength = 0.5 range(0.0, 1.0);
 *   param color tint = vec4(1.0, 0.0, 0.0, 1.0);
 *   param texture2d albedo;
 *   attribute vec2 position;
 *   varying vec2 uv;
 *   vertex { uv = position; return vec4(position, 0.0, 1.0); }
 *   fragment { let base = sample(albedo, uv); return mix(base, tint, strength); }
 * }
 * }</pre>
 *
 * <p>Typen: {@code float}, {@code vec2..vec4}, {@code color} (= {@code vec4}), {@code texture2d} (nur als
 * {@code param}). Anweisungen: {@code let}, {@code var}, Zuweisung, {@code if/else}, {@code return}.
 * {@code sample} ist nur auf oberster Ebene des Fragment-Blocks vor dem ersten {@code if} erlaubt (WGSL verlangt
 * uniformen Kontrollfluss). Bezeichner erhalten in beiden Ausgaben den Vorsatz {@code k_}.</p>
 *
 * @param name         Name des Shaders
 * @param parameters   typisierte Materialparameter in Deklarationsreihenfolge
 * @param glslVertex   GLSL-Vertex-Rumpf ohne {@code #version} (Vorspann: {@link ShaderDialect#apply(String)})
 * @param glslFragment GLSL-Fragment-Rumpf ohne {@code #version}
 * @param wgsl         WGSL-Modul mit den Einstiegspunkten {@code vs_main} und {@code fs_main}
 */
public record Kshader(String name, List<Parameter> parameters, String glslVertex, String glslFragment, String wgsl) {

    /**
     * Typisierter Materialparameter.
     *
     * @param name     Name im Quelltext (Uniform-Name ist {@code k_name})
     * @param type     {@code float}, {@code vec2}, {@code vec3}, {@code vec4} oder {@code texture2d}
     * @param defaults Vorgabewerte je Komponente, leer ohne Vorgabe
     * @param min      untere Grenze oder {@link Double#NEGATIVE_INFINITY}
     * @param max      obere Grenze oder {@link Double#POSITIVE_INFINITY}
     */
    public record Parameter(String name, String type, List<Double> defaults, double min, double max) {

        /** Kopiert die Vorgabewerte. */
        public Parameter {
            defaults = List.copyOf(defaults);
        }
    }

    /** Kopiert die Parameterliste. */
    public Kshader {
        parameters = List.copyOf(parameters);
    }

    /**
     * Übersetzt einen {@code kshader}-Quelltext nach GLSL und WGSL.
     *
     * @param source Quelltext
     * @return Ergebnis
     * @throws KshaderException bei Syntax- oder Typfehlern
     */
    public static Kshader compile(String source) {
        return new KshaderCompiler(Objects.requireNonNull(source, "source")).compile();
    }
}
