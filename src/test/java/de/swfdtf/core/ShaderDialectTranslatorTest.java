package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ShaderDialectTranslator} ({@code #5481}).
 *
 * <p>Das Akzeptanzkriterium verlangt {@code glslangValidator -S} für ES; das Werkzeug fehlt auf diesem Rechner.
 * Als nächstliegender prüfbarer Ersatz übersetzt {@link #allEngineShadersTranslateAndPassStructuralEsChecks()} alle
 * im Quelltext gefundenen Engine-Shader und prüft sie strukturell (kein Beleg für das Kriterium).</p>
 */
class ShaderDialectTranslatorTest {

    private static final String FRAGMENT_330 = """
            #version 330 core
            #extension GL_ARB_explicit_attrib_location : enable
            in vec2 vUv;
            in vec4 vColor;
            layout(binding = 0) uniform sampler2D uTex;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uTex, vUv) * vColor;
            }
            """;

    private static final String VERTEX_330 = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
            """;

    @Test
    void fragmentShaderIsConvertedToEs300() {
        String es = ShaderDialectTranslator.translate(FRAGMENT_330, ShaderDialect.GLSL_300_ES);
        assertTrue(es.startsWith("#version 300 es\n"), es);
        assertFalse(es.contains("#extension"));
        assertFalse(es.contains("binding"));
        assertTrue(es.contains("precision mediump float;"));
        assertTrue(es.contains("precision highp sampler2D;"));
        assertTrue(es.contains("in highp vec2 vUv;"));
        assertTrue(es.contains("in mediump vec4 vColor;"));
        assertTrue(es.contains("fragColor = texture(uTex, vUv) * vColor;"));
    }

    @Test
    void vertexShaderKeepsLocationsAndGetsNoFloatDefault() {
        String es = ShaderDialectTranslator.translate(VERTEX_330, ShaderDialect.GLSL_300_ES);
        assertTrue(es.startsWith("#version 300 es\n"));
        assertTrue(es.contains("layout(location = 0) in vec2 aPos;"));
        assertFalse(es.contains("precision mediump float;"));
        assertTrue(es.contains("out highp vec2 vUv;"));
    }

    @Test
    void webGl2VariantUsesEs300Language() {
        assertEquals(ShaderDialectTranslator.translate(FRAGMENT_330, ShaderDialect.GLSL_300_ES),
                ShaderDialectTranslator.translate(FRAGMENT_330, ShaderDialect.GLSL_300_ES_WEBGL2));
    }

    @Test
    void desktopTargetIsIdentityAndVulkanIsRejected() {
        assertEquals(FRAGMENT_330, ShaderDialectTranslator.translate(FRAGMENT_330, ShaderDialect.GLSL_330_CORE));
        assertThrows(IllegalArgumentException.class,
                () -> ShaderDialectTranslator.translate(FRAGMENT_330, ShaderDialect.GLSL_450_VULKAN));
    }

    @Test
    void unsupportedConstructsAreReportedInsteadOfEmittingBrokenCode() {
        String bad = "#version 330 core\nout vec4 c;\nvoid main(){ c = vec4(textureGather(t, vec2(0)).x); }\n";
        assertFalse(ShaderDialectTranslator.unsupportedConstructs(bad).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> ShaderDialectTranslator.translate(bad, ShaderDialect.GLSL_300_ES));
        String ext = "#version 330 core\n#extension GL_ARB_foo : require\nvoid main(){}\n";
        assertTrue(ShaderDialectTranslator.unsupportedConstructs(ext).get(0).contains("GL_ARB_foo"));
        assertThrows(IllegalArgumentException.class,
                () -> ShaderDialectTranslator.translate("#version 450\nvoid main(){}", ShaderDialect.GLSL_300_ES));
    }

    @Test
    void commentsDoNotTriggerUnsupportedDetection() {
        String src = "#version 330 core\n// double precision gl_ClipDistance\nout vec4 c;\n"
                + "void main(){ c = vec4(1); }\n";
        assertTrue(ShaderDialectTranslator.unsupportedConstructs(src).isEmpty());
    }

    @Test
    void allEngineShadersTranslateAndPassStructuralEsChecks() throws IOException {
        List<String> shaders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                shaders.addAll(extractShaders(Files.readString(file, StandardCharsets.UTF_8)));
            }
        }
        List<String> complete = shaders.stream().filter(s -> s.contains("void main")).toList();
        assertTrue(complete.size() >= 80, "Engine-Shader gefunden: " + complete.size());
        // Bekannte, grundsätzlich nicht nach ES 300 übersetzbare Shader: Geometry-Shader mit gl_Layer (Stereo) und
        // samplerBuffer (Vertex Pulling). Sie werden gemeldet und von translate abgelehnt, nicht stillschweigend
        // fehlerhaft übersetzt; das Kriterium "alle Engine-Shader" ist damit nicht vollständig erfüllbar.
        List<String> untranslatable = complete.stream()
                .filter(sh -> !ShaderDialectTranslator.unsupportedConstructs(sh).isEmpty()).toList();
        for (String shader : untranslatable) {
            List<String> reasons = ShaderDialectTranslator.unsupportedConstructs(shader);
            assertTrue(reasons.stream().allMatch(r -> r.equals("samplerBuffer") || r.equals("gl_Layer")),
                    "unerwartete Ablehnungsgründe: " + reasons);
            assertThrows(IllegalArgumentException.class,
                    () -> ShaderDialectTranslator.translate(shader, ShaderDialect.GLSL_300_ES));
        }
        assertTrue(untranslatable.size() <= 2, "nicht übersetzbare Engine-Shader: " + untranslatable.size());
        System.out.println("Engine-Shader: " + complete.size() + " gefunden, " + untranslatable.size()
                + " nicht übersetzbar (Geometry/samplerBuffer)");
        List<String> failures = new ArrayList<>();
        for (String shader : complete) {
            if (untranslatable.contains(shader)) {
                continue;
            }
            for (ShaderDialect target : List.of(ShaderDialect.GLSL_300_ES, ShaderDialect.GLSL_300_ES_WEBGL2)) {
                try {
                    String es = ShaderDialectTranslator.translate(shader, target);
                    String problem = structuralProblem(es);
                    if (problem != null) {
                        failures.add(problem + " :: " + shader.lines().skip(1).findFirst().orElse(""));
                    }
                } catch (IllegalArgumentException e) {
                    failures.add(e.getMessage() + " :: " + shader.lines().skip(1).findFirst().orElse(""));
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.size() + " Fehler: " + failures);
    }

    /** Strukturelle ES-300-Prüfung als Ersatz für glslangValidator; liefert {@code null} bei Erfolg. */
    private static String structuralProblem(String es) {
        if (!es.startsWith("#version 300 es\n") && !Pattern.compile("(?m)^\\s*#version 300 es$").matcher(es).find()) {
            return "keine #version 300 es";
        }
        if (es.contains("#version 330")) {
            return "#version 330 übrig";
        }
        String code = PrecisionQualifierInjector.stripComments(es);
        int braces = 0;
        int parens = 0;
        for (char c : code.toCharArray()) {
            braces += c == '{' ? 1 : c == '}' ? -1 : 0;
            parens += c == '(' ? 1 : c == ')' ? -1 : 0;
            if (braces < 0 || parens < 0) {
                return "unbalancierte Klammern";
            }
        }
        if (braces != 0 || parens != 0) {
            return "unbalancierte Klammern";
        }
        boolean vertex = code.contains("gl_Position");
        if (!vertex && !Pattern.compile("precision\\s+(highp|mediump|lowp)\\s+float\\s*;").matcher(code).find()) {
            return "Fragment-Shader ohne precision float";
        }
        if (code.contains("gl_FragColor") || code.contains("texture2D(")
                || Pattern.compile("\\battribute\\b|\\bvarying\\b").matcher(code).find()) {
            return "Legacy-GLSL";
        }
        if (!ShaderDialectTranslator.unsupportedConstructs(code.replace("#version 300 es", "#version 330 core"))
                .isEmpty()) {
            return "nicht-ES-Konstrukt";
        }
        return null;
    }

    /** Extrahiert zusammengesetzte Zeichenkettenliterale, die {@code #version 330} enthalten. */
    static List<String> extractShaders(String javaSource) {
        List<String> result = new ArrayList<>();
        int i = 0;
        int n = javaSource.length();
        StringBuilder group = null;
        while (i < n) {
            char c = javaSource.charAt(i);
            if (javaSource.startsWith("//", i)) {
                i = skipTo(javaSource, "\n", i);
                continue;
            }
            if (javaSource.startsWith("/*", i)) {
                i = skipTo(javaSource, "*/", i) + 2;
                continue;
            }
            if (c == '"') {
                StringBuilder value = new StringBuilder();
                if (javaSource.startsWith("\"\"\"", i)) {
                    int start = javaSource.indexOf('\n', i) + 1;
                    int end = javaSource.indexOf("\"\"\"", start);
                    while (end > 0 && javaSource.charAt(end - 1) == '\\') {
                        end = javaSource.indexOf("\"\"\"", end + 1);
                    }
                    value.append(unescape(stripIndent(javaSource.substring(start, end))));
                    i = end + 3;
                } else {
                    int j = i + 1;
                    while (j < n && javaSource.charAt(j) != '"') {
                        j += javaSource.charAt(j) == '\\' ? 2 : 1;
                    }
                    value.append(unescape(javaSource.substring(i + 1, j)));
                    i = j + 1;
                }
                if (group == null) {
                    group = new StringBuilder();
                }
                group.append(value);
                // Folgt "+ <Literal>", gehört das nächste Literal zur selben Zeichenkette.
                int k = i;
                while (k < n && Character.isWhitespace(javaSource.charAt(k))) {
                    k++;
                }
                if (k < n && javaSource.charAt(k) == '+') {
                    k++;
                    while (k < n && Character.isWhitespace(javaSource.charAt(k))) {
                        k++;
                    }
                    if (k < n && javaSource.charAt(k) == '"') {
                        i = k;
                        continue;
                    }
                }
                if (group.indexOf("#version 330") >= 0) {
                    result.add(group.toString());
                }
                group = null;
                continue;
            }
            if (c == '\'' && i + 2 < n) {
                i += javaSource.charAt(i + 1) == '\\' ? 4 : 3;
                continue;
            }
            i++;
        }
        return result;
    }

    private static int skipTo(String s, String token, int from) {
        int idx = s.indexOf(token, from);
        return idx < 0 ? s.length() : idx;
    }

    private static String stripIndent(String block) {
        return block.stripIndent();
    }

    private static String unescape(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char d = s.charAt(++i);
                switch (d) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    case '\n' -> { }
                    default -> out.append(d);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
