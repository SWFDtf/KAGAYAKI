package de.swfdtf.core;

/**
 * Shader-Dialekt eines {@link RenderDevice}-Backends ({@code #5423}, {@code #5426}).
 *
 * <p>Der Dialekt bestimmt die Präambel, die vor jeden backend-neutralen Shader-Rumpf gesetzt wird, sowie die
 * Standard-Genauigkeit der Fragment-Stufe.</p>
 */
public enum ShaderDialect {
    /** Desktop-OpenGL 3.3 Core ({@code #version 330 core}), volle Float-Genauigkeit. */
    GLSL_330_CORE("#version 330 core\n", false),
    /** OpenGL ES 3.0 ({@code #version 300 es}) mit {@code mediump}-Fragmentgenauigkeit. */
    GLSL_300_ES("#version 300 es\nprecision mediump float;\nprecision mediump int;\n", true),
    /** WebGL 2 (GLSL ES 3.00) mit {@code mediump}-Fragmentgenauigkeit. */
    GLSL_300_ES_WEBGL2("#version 300 es\nprecision mediump float;\nprecision mediump int;\n", true),
    /** Vulkan-GLSL 4.50 ({@code #version 450}) für SPIR-V-Erzeugung, volle Float-Genauigkeit ({@code #4627}). */
    GLSL_450_VULKAN("#version 450\n", false),

    /** WGSL für WebGPU ({@code #5514}); ohne Vorspann. */
    WGSL("", false);

    private final String preamble;
    private final boolean mediumPrecision;

    ShaderDialect(String preamble, boolean mediumPrecision) {
        this.preamble = preamble;
        this.mediumPrecision = mediumPrecision;
    }

    /**
     * Dialektspezifische Präambel (Versionszeile und Präzisionsqualifizierer).
     *
     * @return Präambel mit abschließendem Zeilenumbruch
     */
    public String preamble() {
        return preamble;
    }

    /**
     * Gibt an, ob Fragment-Berechnungen standardmäßig in {@code mediump} (FP16) erfolgen.
     *
     * @return {@code true} für ES-/WebGL-Dialekte
     */
    public boolean mediumPrecision() {
        return mediumPrecision;
    }

    /**
     * Setzt die Präambel vor einen backend-neutralen Shader-Rumpf.
     *
     * @param body Shader-Rumpf ohne {@code #version}-Zeile
     * @return vollständiger Shader-Quelltext im Dialekt
     * @throws IllegalArgumentException wenn der Rumpf bereits eine {@code #version}-Zeile enthält
     */
    public String apply(String body) {
        if (body.contains("#version")) {
            throw new IllegalArgumentException("Shader-Rumpf darf keine #version-Zeile enthalten");
        }
        return preamble + body;
    }
}
