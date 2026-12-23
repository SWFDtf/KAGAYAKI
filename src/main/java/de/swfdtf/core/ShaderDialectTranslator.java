package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GLSL-Dialektübersetzer ({@code #5481}): wandelt GLSL-330-Core-Shader in GLSL ES 300 und WebGL2-kompatible
 * Varianten um.
 *
 * <p>Schritte: {@code #version 330 core} → {@code #version 300 es}; harmlose {@code #extension}-Zeilen der
 * Desktop-Welt ({@code GL_ARB_explicit_attrib_location} u. ä., in ES 3.00 Kernfunktion) entfallen;
 * {@code layout(binding = N)} (erst ab ES 3.1) wird entfernt; anschließend ergänzt der
 * {@link PrecisionQualifierInjector} Präzisionsangaben. Konstrukte, die ES 3.00 nicht kennt (z. B.
 * {@code gl_ClipDistance}, {@code double}, {@code sampler2DRect}, {@code textureGather}, Image-/Atomic-Zugriffe),
 * lassen die Übersetzung mit {@link IllegalArgumentException} scheitern, statt unübersetzbaren Code zu erzeugen
 * ({@link #unsupportedConstructs(String)}).</p>
 *
 * <p>GLSL ES 300 ist die Shader-Sprache von WebGL 2; {@link ShaderDialect#GLSL_300_ES_WEBGL2} erzeugt daher denselben
 * Quelltext. Zusätzlich gilt für WebGL 2 die strengere Regel, dass keinerlei {@code #extension}-Zeile übrig bleiben
 * darf.</p>
 */
public final class ShaderDialectTranslator {

    private static final Pattern VERSION_330 = Pattern.compile("(?m)^([ \\t]*)#version\\s+330(?:\\s+core)?[ \\t]*$");
    private static final Pattern EXTENSION_LINE = Pattern.compile("(?m)^[ \\t]*#extension\\s+(\\w+)\\s*:\\s*\\w+"
            + "[ \\t]*\\r?\\n?");
    private static final Set<String> HARMLESS_EXTENSIONS = Set.of(
            "GL_ARB_explicit_attrib_location", "GL_ARB_separate_shader_objects", "GL_ARB_shading_language_420pack",
            "GL_ARB_explicit_uniform_location", "GL_ARB_gpu_shader5");
    private static final Pattern BINDING_QUALIFIER = Pattern.compile("(layout\\s*\\()([^)]*)\\)");
    private static final List<Pattern> UNSUPPORTED = List.of(
            Pattern.compile("\\bgl_ClipDistance\\b"),
            Pattern.compile("\\bgl_PrimitiveID\\b"),
            Pattern.compile("\\bgl_Layer\\b"),
            Pattern.compile("\\b(?:double|dvec[234]|dmat[234])\\b"),
            Pattern.compile("\\b[iu]?sampler(?:1D|Rect|Buffer|2DMS)\\w*\\b"),
            Pattern.compile("\\btexture(?:Gather|QueryLod|QueryLevels)\\w*\\s*\\("),
            Pattern.compile("\\b(?:image(?:Load|Store|Size)|atomic\\w+)\\s*\\("),
            Pattern.compile("\\b(?:fma|findLSB|findMSB|bitfieldExtract|bitfieldInsert|bitfieldReverse|bitCount)"
                    + "\\s*\\("),
            Pattern.compile("\\blayout\\s*\\([^)]*\\b(?:origin_upper_left|pixel_center_integer)\\b"),
            Pattern.compile("\\bnoperspective\\b"),
            Pattern.compile("\\btexture[123]D\\w*\\s*\\("));

    private ShaderDialectTranslator() {
    }

    /**
     * Übersetzt einen GLSL-330-Core-Shader.
     *
     * @param glsl330 Shader-Quelltext mit {@code #version 330 core}
     * @param target  Zieldialekt ({@link ShaderDialect#GLSL_300_ES} oder {@link ShaderDialect#GLSL_300_ES_WEBGL2});
     *                {@link ShaderDialect#GLSL_330_CORE} liefert den Quelltext unverändert
     * @return Quelltext im Zieldialekt
     * @throws IllegalArgumentException bei fehlender {@code #version 330}-Zeile, nicht unterstütztem Zieldialekt oder
     *                                  nicht übersetzbaren Konstrukten
     */
    public static String translate(String glsl330, ShaderDialect target) {
        Objects.requireNonNull(glsl330, "glsl330");
        Objects.requireNonNull(target, "target");
        if (target == ShaderDialect.GLSL_330_CORE) {
            return glsl330;
        }
        if (target == ShaderDialect.GLSL_450_VULKAN || target == ShaderDialect.WGSL) {
            throw new IllegalArgumentException("Zieldialekt nicht unterstützt: " + target);
        }
        if (!VERSION_330.matcher(glsl330).find()) {
            throw new IllegalArgumentException("Erwartet '#version 330 core'");
        }
        List<String> problems = unsupportedConstructs(glsl330);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Nicht nach GLSL ES 300 übersetzbar: " + problems);
        }
        String text = VERSION_330.matcher(glsl330).replaceFirst("$1#version 300 es");
        text = stripExtensions(text);
        text = stripBindings(text);
        String result = PrecisionQualifierInjector.inject(text).source();
        if (target == ShaderDialect.GLSL_300_ES_WEBGL2 && result.contains("#extension")) {
            throw new IllegalArgumentException("WebGL 2 erlaubt keine #extension-Zeilen in der Übersetzung");
        }
        return result;
    }

    /**
     * Listet Konstrukte, die GLSL ES 300 nicht kennt.
     *
     * @param glsl330 Shader-Quelltext
     * @return Fundstellen (leer, wenn übersetzbar); ebenso nicht harmlose {@code #extension}-Zeilen
     */
    public static List<String> unsupportedConstructs(String glsl330) {
        String code = PrecisionQualifierInjector.stripComments(glsl330);
        List<String> found = new ArrayList<>();
        for (Pattern p : UNSUPPORTED) {
            Matcher m = p.matcher(code);
            if (m.find()) {
                found.add(m.group().strip());
            }
        }
        Matcher ext = EXTENSION_LINE.matcher(code);
        while (ext.find()) {
            if (!HARMLESS_EXTENSIONS.contains(ext.group(1))) {
                found.add("#extension " + ext.group(1));
            }
        }
        return found;
    }

    private static String stripExtensions(String text) {
        Matcher m = EXTENSION_LINE.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(out, "");
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String stripBindings(String text) {
        Matcher m = BINDING_QUALIFIER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            List<String> kept = new ArrayList<>();
            for (String part : m.group(2).split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("binding")) {
                    kept.add(trimmed);
                }
            }
            String replacement = kept.isEmpty() ? "" : "layout(" + String.join(", ", kept) + ")";
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }
}
