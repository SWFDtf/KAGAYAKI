package de.swfdtf.web.gpu;

import com.google.gson.Gson;
import de.swfdtf.graphics.PostFxComposer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WebGPU-Export der Post-FX-Kette ({@code #1611}): übersetzt den kompilierten {@code FrameGraph2D} eines
 * {@link PostFxComposer} in einen Plan aus WGSL-Pässen und schreibt das lauffähige Bundle.
 *
 * <p>Jede Effektformel steht nur einmal da und wird nach WGSL (Browser) und GLSL 330 (Desktop-Referenz)
 * ausgeschrieben. Der Effekt ergibt sich aus dem Passnamen bis zum ersten {@code _}; unterstützt sind
 * {@code grayscale}, {@code invert}, {@code vignette}, {@code blur}, {@code tonemap} und {@code combine}.</p>
 */
public final class WebGpuRenderBackend {

    private record Effect(int inputs, String body) {
    }

    // Kurzform: $1…$4 = Variablentyp (float…vec4), v2/v3/v4 = Konstruktoren.
    private static final Map<String, Effect> EFFECTS = Map.of(
            "grayscale", new Effect(1, """
                    $4 c = load0(0, 0);
                    $1 l = dot(c.rgb, v3(0.2126, 0.7152, 0.0722));
                    return v4(l, l, l, c.a);"""),
            "invert", new Effect(1, """
                    $4 c = load0(0, 0);
                    return v4(v3(1.0, 1.0, 1.0) - c.rgb, c.a);"""),
            "vignette", new Effect(1, """
                    $4 c = load0(0, 0);
                    $2 uv = pos() / size();
                    $1 d = distance(uv, v2(0.5, 0.5));
                    return v4(c.rgb * clamp(1.0 - d * d * 1.5, 0.0, 1.0), c.a);"""),
            "blur", new Effect(1, """
                    $4 sum = load0(-1, -1) + load0(0, -1) + load0(1, -1) + load0(-1, 0) + load0(0, 0)
                        + load0(1, 0) + load0(-1, 1) + load0(0, 1) + load0(1, 1);
                    return sum / 9.0;"""),
            "tonemap", new Effect(1, """
                    $4 c = load0(0, 0);
                    return v4(c.rgb / (v3(1.0, 1.0, 1.0) + c.rgb), c.a);"""),
            "combine", new Effect(2, """
                    $4 a = load0(0, 0);
                    $4 b = load1(0, 0);
                    return v4(a.rgb + b.rgb * 0.5, a.a);"""));

    private static final Pattern DECLARATION = Pattern.compile("\\$([1-4]) ");

    /**
     * Ein übersetzter Pass.
     *
     * @param name   Passname
     * @param inputs Eingangspuffer
     * @param output Ausgangspuffer
     * @param wgsl   WebGPU-Shader (Vertex {@code vs}, Fragment {@code fs})
     * @param glsl   GLSL-330-Fragmentshader derselben Formel
     */
    public record Pass(String name, List<String> inputs, String output, String wgsl, String glsl) {
    }

    /**
     * Ausführungsplan in der Reihenfolge des FrameGraphen.
     *
     * @param width   Breite
     * @param height  Höhe
     * @param passes  Pässe
     * @param present angezeigter Puffer
     */
    public record Plan(int width, int height, List<Pass> passes, String present) {
    }

    private WebGpuRenderBackend() {
    }

    /**
     * Übersetzt eine Post-FX-Deklaration.
     *
     * @param dsl    Text im Format von {@link PostFxComposer#parse}
     * @param width  Breite
     * @param height Höhe
     * @return Plan
     * @throws IllegalArgumentException bei unbekanntem Effekt, falscher Eingangszahl oder unlösbarem Graphen
     */
    public static Plan compile(String dsl, int width, int height) {
        List<Pass> passes = new ArrayList<>();
        String present = PostFxComposer.SCENE;
        try (PostFxComposer composer = PostFxComposer.parse(dsl, width, height,
                new PostFxComposer.CountingAllocator(), java.util.EnumSet.of(
                        de.swfdtf.graphics.GpuTextureFormat.RGBA16F))) {
            String previous = PostFxComposer.SCENE;
            Map<String, List<String>> inputs = new java.util.HashMap<>();
            for (PostFxComposer.PassSpec spec : composer.passes()) {
                if (spec.enabled()) {
                    inputs.put(spec.name(), spec.inputs().isEmpty() ? List.of(previous) : spec.inputs());
                    previous = spec.output();
                }
            }
            for (String name : composer.passOrder()) {
                for (PostFxComposer.PassSpec spec : composer.passes()) {
                    if (spec.name().equals(name)) {
                        passes.add(translate(spec, inputs.get(name)));
                    }
                }
            }
            for (String line : composer.toDsl().split("\n")) {
                if (line.startsWith("present ")) {
                    present = line.substring("present ".length());
                }
            }
            if (present.equals(PostFxComposer.SCENE) && !passes.isEmpty() && !dsl.contains("present ")) {
                present = previous;
            }
        }
        return new Plan(width, height, List.copyOf(passes), present);
    }

    private static Pass translate(PostFxComposer.PassSpec spec, List<String> inputs) {
        String kind = spec.name().split("_", 2)[0];
        Effect effect = EFFECTS.get(kind);
        if (effect == null) {
            throw new IllegalArgumentException("Kein WGSL-Effekt für Pass '" + spec.name() + "'");
        }
        if (inputs.size() != effect.inputs()) {
            throw new IllegalArgumentException("Pass '" + spec.name() + "' braucht " + effect.inputs() + " Eingänge");
        }
        return new Pass(spec.name(), inputs, spec.output(), wgsl(effect), glsl(effect));
    }

    private static String wgsl(Effect effect) {
        StringBuilder out = new StringBuilder("""
                var<private> fragment: vec4f;
                @vertex fn vs(@builtin(vertex_index) i: u32) -> @builtin(position) vec4f {
                  return vec4f(f32((i << 1u) & 2u) * 2.0 - 1.0, f32(i & 2u) * 2.0 - 1.0, 0.0, 1.0);
                }
                """);
        for (int i = 0; i < effect.inputs(); i++) {
            out.append("@group(0) @binding(").append(i).append(") var t").append(i).append(": texture_2d<f32>;\n")
                    .append("fn load").append(i).append("(dx: i32, dy: i32) -> vec4f {\n")
                    .append("  let p = clamp(vec2i(fragment.xy) + vec2i(dx, dy), vec2i(0), vec2i(textureDimensions(t")
                    .append(i).append(")) - 1);\n  return textureLoad(t").append(i).append(", p, 0);\n}\n");
        }
        out.append("fn pos() -> vec2f { return fragment.xy; }\n")
                .append("fn size() -> vec2f { return vec2f(textureDimensions(t0)); }\n")
                .append("@fragment fn fs(@builtin(position) p: vec4f) -> @location(0) vec4f {\n  fragment = p;\n");
        String body = DECLARATION.matcher(effect.body()).replaceAll("let ")
                .replace("v2(", "vec2f(").replace("v3(", "vec3f(").replace("v4(", "vec4f(");
        return out.append(body).append("\n}\n").toString();
    }

    private static String glsl(Effect effect) {
        StringBuilder out = new StringBuilder("#version 330 core\nout vec4 color;\n");
        for (int i = 0; i < effect.inputs(); i++) {
            out.append("uniform sampler2D t").append(i).append(";\n")
                    .append("vec4 load").append(i).append("(int dx, int dy) {\n")
                    .append("  ivec2 p = clamp(ivec2(gl_FragCoord.xy) + ivec2(dx, dy), ivec2(0), textureSize(t")
                    .append(i).append(", 0) - 1);\n  return texelFetch(t").append(i).append(", p, 0);\n}\n");
        }
        out.append("vec2 pos() { return gl_FragCoord.xy; }\n")
                .append("vec2 size() { return vec2(textureSize(t0, 0)); }\n")
                .append("vec4 effect() {\n");
        Matcher matcher = DECLARATION.matcher(effect.body());
        String body = matcher.replaceAll(m -> (m.group(1).equals("1") ? "float" : "vec" + m.group(1)) + " ")
                .replace("v2(", "vec2(").replace("v3(", "vec3(").replace("v4(", "vec4(");
        return out.append(body).append("\n}\nvoid main() { color = effect(); }\n").toString();
    }

    /**
     * Schreibt das Bundle ({@code index.html}, {@code postfx.js}, {@code plan.json}, {@code scene.bin}).
     *
     * @param plan  Plan
     * @param scene Eingangsbild, RGBA8, Zeile 0 zuerst
     * @param dir   Zielordner
     * @throws IOException bei Schreibfehlern
     */
    public static void export(Plan plan, byte[] scene, Path dir) throws IOException {
        Objects.requireNonNull(plan, "plan");
        if (scene.length != plan.width() * plan.height() * 4) {
            throw new IllegalArgumentException("Szene passt nicht zur Größe");
        }
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("plan.json"), new Gson().toJson(plan), StandardCharsets.UTF_8);
        Files.write(dir.resolve("scene.bin"), scene);
        copyResource("postfx.js", dir);
        writeHtml(dir, "KAGAYAKI Post-FX (WebGPU)", "postfx.js");
    }

    static void copyResource(String name, Path dir) throws IOException {
        try (InputStream in = WebGpuRenderBackend.class.getResourceAsStream(name)) {
            Files.write(dir.resolve(name), Objects.requireNonNull(in, name).readAllBytes());
        }
    }

    static void writeHtml(Path dir, String title, String script) throws IOException {
        Files.writeString(dir.resolve("index.html"), "<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\">"
                + "<title>" + title + "</title><style>html,body{margin:0;background:#000;color:#f5f5f7;"
                + "font:15px -apple-system,sans-serif}canvas{display:block;max-width:100%;margin:auto}"
                + "#status{position:fixed;left:16px;bottom:12px}</style></head><body><canvas></canvas>"
                + "<p id=\"status\" role=\"status\"></p><script src=\"" + script + "\"></script></body></html>",
                StandardCharsets.UTF_8);
    }
}
