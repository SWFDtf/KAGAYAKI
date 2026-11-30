package de.swfdtf.core;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Shader-Permutation-Varianten-Manager mit Pre-Warming-Cache ({@code #1644}).
 *
 * <p>Jede Variante wird durch einen 64-Bit-Bitmask-Key identifiziert (Bit {@code i} = {@link Feature} mit Ordinal
 * {@code i}); der Cache setzt die passenden {@code #define}s direkt hinter die {@code #version}-Zeile der
 * Vorlagen. {@link #prewarm(Collection)} kompiliert, linkt und „wärmt“ (Probe-Draw gegen treiberseitig verzögertes
 * Kompilieren) alle aktiven Varianten während des Ladens. {@link #acquire(long)} im Renderloop liefert dann nur noch
 * Cache-Treffer; ein Fehlgriff wird als Laufzeit-Compile gezählt und mit seiner Dauer protokolliert.</p>
 */
public final class ShaderPermutationCache implements AutoCloseable {

    /** Schaltbare Shader-Merkmale (Bit = Ordinal). */
    public enum Feature {
        /** GPU-Skinning über Knochenmatrizen. */
        SKINNING,
        /** Hardware-Instancing. */
        INSTANCING,
        /** Toon-/Cel-Shading. */
        TOON,
        /** Distanznebel. */
        FOG,
        /** Alpha-Test mit {@code discard}. */
        ALPHA_TEST;

        /**
         * Bit dieses Merkmals im Variantenschlüssel.
         *
         * @return Bitmaske
         */
        public long bit() {
            return 1L << ordinal();
        }
    }

    /** Übersetzt Quelltexte einer Variante in ein Programm. */
    public interface VariantCompiler {
        /**
         * Kompiliert und linkt eine Variante.
         *
         * @param key            Variantenschlüssel
         * @param vertexSource   Vertex-Shader inkl. {@code #define}s
         * @param fragmentSource Fragment-Shader inkl. {@code #define}s
         * @return Programm-Handle
         */
        int compile(long key, String vertexSource, String fragmentSource);

        /**
         * Erzwingt die endgültige Treiber-Übersetzung (z. B. Probe-Draw); Standard: nichts.
         *
         * @param program Programm-Handle
         */
        default void warm(int program) {
        }

        /**
         * Gibt ein Programm frei.
         *
         * @param program Programm-Handle
         */
        void destroy(int program);
    }

    private static final long VALID_BITS = (1L << Feature.values().length) - 1;

    private final String vertexTemplate;
    private final String fragmentTemplate;
    private final VariantCompiler compiler;
    private final Map<Long, Integer> programs = new HashMap<>();
    private long runtimeCompiles;
    private long maxRuntimeCompileNanos;
    private long prewarmNanos;

    /**
     * Erzeugt den Cache.
     *
     * @param vertexTemplate   Vertex-Vorlage mit {@code #version}-Zeile
     * @param fragmentTemplate Fragment-Vorlage mit {@code #version}-Zeile
     * @param compiler         Übersetzer
     */
    public ShaderPermutationCache(String vertexTemplate, String fragmentTemplate, VariantCompiler compiler) {
        this.vertexTemplate = Objects.requireNonNull(vertexTemplate, "vertexTemplate");
        this.fragmentTemplate = Objects.requireNonNull(fragmentTemplate, "fragmentTemplate");
        this.compiler = Objects.requireNonNull(compiler, "compiler");
    }

    /**
     * Bildet den Variantenschlüssel aus Merkmalen.
     *
     * @param features Merkmale
     * @return 64-Bit-Schlüssel
     */
    public static long key(Feature... features) {
        long k = 0;
        for (Feature f : features) {
            k |= f.bit();
        }
        return k;
    }

    /**
     * Erzeugt die {@code #define}-Zeilen eines Schlüssels.
     *
     * @param key Variantenschlüssel
     * @return Define-Block (eine Zeile je Merkmal)
     */
    public static String defines(long key) {
        if ((key & ~VALID_BITS) != 0) {
            throw new IllegalArgumentException("Unbekannte Merkmalsbits: 0x" + Long.toHexString(key & ~VALID_BITS));
        }
        StringBuilder sb = new StringBuilder();
        for (Feature f : Feature.values()) {
            if ((key & f.bit()) != 0) {
                sb.append("#define ").append(f.name()).append(" 1\n");
            }
        }
        return sb.toString();
    }

    /**
     * Setzt die Defines eines Schlüssels hinter die {@code #version}-Zeile einer Vorlage.
     *
     * @param template Vorlage
     * @param key      Variantenschlüssel
     * @return Variantenquelltext
     */
    public static String specialize(String template, long key) {
        String defs = defines(key);
        int nl = template.indexOf('\n');
        if (template.startsWith("#version") && nl >= 0) {
            return template.substring(0, nl + 1) + defs + template.substring(nl + 1);
        }
        return defs + template;
    }

    /**
     * Kompiliert und wärmt alle noch nicht vorhandenen Varianten (Ladephase).
     *
     * @param keys aktive Variantenschlüssel
     * @return Anzahl neu kompilierter Varianten
     */
    public int prewarm(Collection<Long> keys) {
        long t0 = System.nanoTime();
        int compiled = 0;
        for (long key : keys) {
            if (!programs.containsKey(key)) {
                int program = build(key);
                compiler.warm(program);
                compiled++;
            }
        }
        prewarmNanos += System.nanoTime() - t0;
        return compiled;
    }

    /**
     * Liefert das Programm einer Variante (Renderloop). Ein Cache-Fehlgriff kompiliert synchron und wird als
     * Laufzeit-Compile gezählt.
     *
     * @param key Variantenschlüssel
     * @return Programm-Handle
     */
    public int acquire(long key) {
        Integer program = programs.get(key);
        if (program != null) {
            return program;
        }
        long t0 = System.nanoTime();
        int built = build(key);
        long dt = System.nanoTime() - t0;
        runtimeCompiles++;
        maxRuntimeCompileNanos = Math.max(maxRuntimeCompileNanos, dt);
        return built;
    }

    private int build(long key) {
        int program = compiler.compile(key, specialize(vertexTemplate, key), specialize(fragmentTemplate, key));
        programs.put(key, program);
        return program;
    }

    /**
     * Prüft, ob eine Variante im Cache liegt.
     *
     * @param key Variantenschlüssel
     * @return {@code true} bei Cache-Treffer
     */
    public boolean contains(long key) {
        return programs.containsKey(key);
    }

    /**
     * Anzahl gecachter Varianten.
     *
     * @return Varianten
     */
    public int size() {
        return programs.size();
    }

    /**
     * Anzahl der Compiles, die im Renderloop (Cache-Fehlgriff) stattfanden.
     *
     * @return Laufzeit-Compiles
     */
    public long runtimeCompiles() {
        return runtimeCompiles;
    }

    /**
     * Längster Laufzeit-Compile.
     *
     * @return Nanosekunden
     */
    public long maxRuntimeCompileNanos() {
        return maxRuntimeCompileNanos;
    }

    /**
     * Gesamtdauer aller Pre-Warm-Phasen.
     *
     * @return Nanosekunden
     */
    public long prewarmNanos() {
        return prewarmNanos;
    }

    /**
     * OpenGL-Übersetzer (aktueller GL-3.3-Kontext erforderlich).
     *
     * @param warmDraw Probe-Draw mit gebundenem Programm (Renderer-spezifisch: VAO/FBO wie im Spiel), oder
     *                 {@code null} für reines Kompilieren
     * @return Übersetzer
     */
    public static VariantCompiler openGl(IntConsumer warmDraw) {
        return new VariantCompiler() {
            @Override
            public int compile(long key, String vertexSource, String fragmentSource) {
                int vs = shader(GL20.GL_VERTEX_SHADER, vertexSource, key);
                int fs = shader(GL20.GL_FRAGMENT_SHADER, fragmentSource, key);
                int p = GL20.glCreateProgram();
                GL20.glAttachShader(p, vs);
                GL20.glAttachShader(p, fs);
                GL20.glLinkProgram(p);
                GL20.glDeleteShader(vs);
                GL20.glDeleteShader(fs);
                if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
                    String log = GL20.glGetProgramInfoLog(p);
                    GL20.glDeleteProgram(p);
                    throw new IllegalStateException("Variante 0x" + Long.toHexString(key) + " linkt nicht: " + log);
                }
                return p;
            }

            @Override
            public void warm(int program) {
                if (warmDraw != null) {
                    GL20.glUseProgram(program);
                    warmDraw.accept(program);
                }
            }

            @Override
            public void destroy(int program) {
                GL20.glDeleteProgram(program);
            }
        };
    }

    private static int shader(int type, String source, long key) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, source);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) != GL11.GL_TRUE) {
            String log = GL20.glGetShaderInfoLog(s);
            GL20.glDeleteShader(s);
            throw new IllegalStateException("Variante 0x" + Long.toHexString(key) + " kompiliert nicht: " + log);
        }
        return s;
    }

    @Override
    public void close() {
        programs.values().forEach(compiler::destroy);
        programs.clear();
    }
}
