package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Präzisionsqualifizierer-Injektion für mobile GPUs ({@code #5482}).
 *
 * <p>Arbeitet auf GLSL-ES-300-Quelltext (z. B. Ausgabe des {@link ShaderDialectTranslator}):</p>
 * <ul>
 *   <li>Ergänzt fehlende {@code precision}-Angaben: Fragment-Stufe {@code precision <default> float;} (Pflicht in
 *       ES) und {@code precision highp <sampler>;} für jeden benutzten Sampler-Typ (Standard wäre {@code lowp},
 *       was Texturwerte auf 8 Bit begrenzt).</li>
 *   <li>Markiert Varyings per Heuristik: Gleitkomma-Varyings mit Präzisionsbedarf (Koordinaten, Positionen,
 *       Distanzen, Verläufe; oder als Argument von {@code texture*}/{@code mix}/{@code smoothstep}/{@code step})
 *       erhalten {@code highp}, reine Farb-/Alpha-Varyings {@code mediump}. Bereits qualifizierte Varyings bleiben
 *       unverändert.</li>
 *   <li>Standard-Fließkommagenauigkeit der Fragment-Stufe: {@code mediump} (schnell auf Mali/Adreno), aber
 *       {@code highp}, sobald {@code gl_FragCoord} gelesen wird; Uniforms mit Namen wie {@code time}, {@code pos},
 *       {@code offset}, {@code resolution} werden ebenfalls {@code highp} markiert.</li>
 * </ul>
 */
public final class PrecisionQualifierInjector {

    /**
     * Ergebnis der Injektion.
     *
     * @param source               Quelltext mit injizierten Präzisionsangaben
     * @param fragment             {@code true} für Fragment-, {@code false} für Vertex-Shader
     * @param defaultFloatPrecision ergänzte Standardpräzision für {@code float} (leer, wenn nichts ergänzt wurde)
     * @param highpVaryings        als {@code highp} markierte Varyings
     * @param mediumpVaryings      als {@code mediump} markierte Varyings
     * @param highpUniforms        als {@code highp} markierte Uniforms
     */
    public record Result(String source, boolean fragment, String defaultFloatPrecision,
                         List<String> highpVaryings, List<String> mediumpVaryings, List<String> highpUniforms) {

        /** Erzeugt unveränderliche Kopien der Listen. */
        public Result {
            highpVaryings = List.copyOf(highpVaryings);
            mediumpVaryings = List.copyOf(mediumpVaryings);
            highpUniforms = List.copyOf(highpUniforms);
        }
    }

    private static final Pattern VARYING_DECL = Pattern.compile(
            "(?m)^([ \\t]*(?:layout\\s*\\([^)]*\\)\\s*)?(?:(?:flat|smooth|centroid)\\s+)*)(in|out)\\s+"
                    + "(float|vec[234]|mat[234](?:x[234])?)\\s+([A-Za-z_][A-Za-z0-9_]*(?:\\s*,\\s*[A-Za-z_]"
                    + "[A-Za-z0-9_]*)*)\\s*;");
    private static final Pattern UNIFORM_DECL = Pattern.compile(
            "(?m)^([ \\t]*(?:layout\\s*\\([^)]*\\)\\s*)?)uniform\\s+(float|vec[234]|mat[234])\\s+"
                    + "([A-Za-z_][A-Za-z0-9_]*)\\s*;");
    private static final Pattern FLOAT_PRECISION = Pattern.compile("(?m)^\\s*precision\\s+(?:highp|mediump|lowp)"
            + "\\s+float\\s*;");
    private static final Pattern SAMPLER_TYPE = Pattern.compile("\\b(?:u|i)?sampler(?:2D|3D|Cube|2DArray)"
            + "(?:Shadow)?\\b");
    private static final Pattern HIGHP_NAME = Pattern.compile(
            "(?i)(uv|tex|coord|pos|world|frag|grad|dist|depth|normal|view|light|ray|dir|phase|angle|"
                    + "(^|_)t(_|$)|time)");
    private static final Pattern COLOR_NAME = Pattern.compile("(?i)(color|colour|tint|alpha|rgb|^c_)");
    private static final Pattern HIGHP_UNIFORM_NAME = Pattern.compile("(?i)(time|pos|offset|resolution|size|"
            + "origin|scale|center|range)");

    private PrecisionQualifierInjector() {
    }

    /**
     * Injiziert Präzisionsangaben.
     *
     * @param es300Source GLSL-ES-300-Quelltext mit {@code #version 300 es}
     * @return Ergebnis mit neuem Quelltext und den getroffenen Entscheidungen
     * @throws IllegalArgumentException wenn der Quelltext keine {@code #version 300 es}-Zeile enthält
     */
    public static Result inject(String es300Source) {
        Objects.requireNonNull(es300Source, "es300Source");
        if (!Pattern.compile("(?m)^\\s*#version\\s+300\\s+es\\b").matcher(es300Source).find()) {
            throw new IllegalArgumentException("Erwartet GLSL ES 300 (#version 300 es)");
        }
        String stripped = stripComments(es300Source);
        boolean vertex = stripped.contains("gl_Position");
        boolean fragment = !vertex;

        List<String> highp = new ArrayList<>();
        List<String> mediump = new ArrayList<>();
        String text = markVaryings(es300Source, stripped, fragment, highp, mediump);
        List<String> highpUniforms = new ArrayList<>();
        if (fragment) {
            text = markUniforms(text, highpUniforms);
        }

        StringBuilder additions = new StringBuilder();
        String defaultFloat = "";
        if (fragment && !FLOAT_PRECISION.matcher(stripped).find()) {
            defaultFloat = stripped.contains("gl_FragCoord") ? "highp" : "mediump";
            additions.append("precision ").append(defaultFloat).append(" float;\n");
        }
        Matcher sampler = SAMPLER_TYPE.matcher(stripped);
        List<String> seen = new ArrayList<>();
        while (sampler.find()) {
            String type = sampler.group();
            if (!seen.contains(type)
                    && !Pattern.compile("precision\\s+(?:highp|mediump|lowp)\\s+" + type + "\\s*;")
                            .matcher(stripped).find()) {
                seen.add(type);
                additions.append("precision highp ").append(type).append(";\n");
            }
        }
        if (!additions.isEmpty()) {
            text = insertAfterHeader(text, additions.toString());
        }
        return new Result(text, fragment, defaultFloat, highp, mediump, highpUniforms);
    }

    private static String markVaryings(String original, String stripped, boolean fragment, List<String> highp,
                                       List<String> mediump) {
        Matcher m = VARYING_DECL.matcher(original);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String direction = m.group(2);
            boolean isVarying = fragment ? "in".equals(direction) : "out".equals(direction);
            if (!isVarying) {
                m.appendReplacement(out, Matcher.quoteReplacement(m.group()));
                continue;
            }
            String prefix = m.group(1);
            String type = m.group(3);
            String[] names = m.group(4).split("\\s*,\\s*");
            // Nur ein Qualifizierer je Deklaration möglich: bei mehreren Namen entscheidet der anspruchsvollste.
            boolean needsHigh = false;
            boolean colorOnly = true;
            for (String name : names) {
                if (needsPrecision(name, stripped)) {
                    needsHigh = true;
                }
                if (!COLOR_NAME.matcher(name).find()) {
                    colorOnly = false;
                }
            }
            String qualifier = needsHigh ? "highp" : colorOnly ? "mediump" : null;
            if (qualifier == null) {
                m.appendReplacement(out, Matcher.quoteReplacement(m.group()));
                continue;
            }
            for (String name : names) {
                (needsHigh ? highp : mediump).add(name);
            }
            m.appendReplacement(out, Matcher.quoteReplacement(
                    prefix + direction + " " + qualifier + " " + type + " " + m.group(4) + ";"));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static boolean needsPrecision(String name, String stripped) {
        if (COLOR_NAME.matcher(name).find() && !HIGHP_NAME.matcher(name).find()) {
            return false;
        }
        if (HIGHP_NAME.matcher(name).find()) {
            return true;
        }
        Pattern inCall = Pattern.compile("\\b(?:texture\\w*|texelFetch|smoothstep|mix|step)\\s*\\([^;]*\\b"
                + Pattern.quote(name) + "\\b");
        return inCall.matcher(stripped).find();
    }

    private static String markUniforms(String text, List<String> names) {
        Matcher m = UNIFORM_DECL.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String name = m.group(3);
            if (HIGHP_UNIFORM_NAME.matcher(name).find()) {
                names.add(name);
                m.appendReplacement(out, Matcher.quoteReplacement(
                        m.group(1) + "uniform highp " + m.group(2) + " " + name + ";"));
            } else {
                m.appendReplacement(out, Matcher.quoteReplacement(m.group()));
            }
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Fügt Text nach dem Kopf aus Kommentaren, {@code #version} und {@code #extension} ein. */
    static String insertAfterHeader(String text, String addition) {
        String[] lines = text.split("\n", -1);
        StringBuilder out = new StringBuilder();
        int i = 0;
        for (; i < lines.length; i++) {
            String trimmed = lines[i].strip();
            boolean header = trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("#version")
                    || trimmed.startsWith("#extension");
            if (!header) {
                break;
            }
            out.append(lines[i]).append('\n');
        }
        out.append(addition);
        for (; i < lines.length; i++) {
            out.append(lines[i]);
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    /**
     * Entfernt Zeilen- und Blockkommentare (Zeilenumbrüche bleiben erhalten).
     *
     * @param source GLSL-Quelltext
     * @return Quelltext ohne Kommentare
     */
    static String stripComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        int n = source.length();
        while (i < n) {
            if (source.startsWith("//", i)) {
                while (i < n && source.charAt(i) != '\n') {
                    i++;
                }
            } else if (source.startsWith("/*", i)) {
                int end = source.indexOf("*/", i + 2);
                int stop = end < 0 ? n : end + 2;
                for (int k = i; k < stop; k++) {
                    if (source.charAt(k) == '\n') {
                        out.append('\n');
                    }
                }
                i = stop;
            } else {
                out.append(source.charAt(i));
                i++;
            }
        }
        return out.toString();
    }
}
