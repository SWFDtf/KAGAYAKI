package de.swfdtf.web.render;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.ShaderDialect;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Uint8Array;

/**
 * Führt einen {@link RenderCommandBuffer} auf einem WebGL-2-Kontext aus ({@code #5436}).
 *
 * <p>Abbildung: Jedes Dreieck ist eine Instanz (Divisor 1) eines 3-Vertex-Zeichenaufrufs; das Vertexlayout liegt in
 * einem VAO, die Ziel-Transformation in einem UBO ({@code Frame}, derzeit Identität, weil der Befehlspuffer keine
 * Uniforms kennt). Bei {@code webglcontextlost} werden Aufrufe verweigert, nach {@code webglcontextrestored} sind alle
 * GL-Objekte neu angelegt.</p>
 */
public final class WebGl2Renderer {

    private static final String VERTEX = """
            precision highp float;
            layout(location = 0) in vec2 aP0;
            layout(location = 1) in vec4 aC0;
            layout(location = 2) in vec2 aP1;
            layout(location = 3) in vec4 aC1;
            layout(location = 4) in vec2 aP2;
            layout(location = 5) in vec4 aC2;
            layout(std140) uniform Frame { vec4 uTransform; };
            out vec4 vColor;
            void main() {
                vec2 p = gl_VertexID == 0 ? aP0 : gl_VertexID == 1 ? aP1 : aP2;
                vColor = gl_VertexID == 0 ? aC0 : gl_VertexID == 1 ? aC1 : aC2;
                gl_Position = vec4(p * uTransform.xy + uTransform.zw, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
            """;

    private final JSObject gl;
    // Vorab gelesen: ein verlorener Kontext meldet 0.
    private final int maxTextureSize;

    /**
     * Erzeugt den Kontext auf einem Canvas.
     *
     * @param canvas  {@code HTMLCanvasElement}
     * @param restore wird nach einem wiederhergestellten Kontext aufgerufen
     * @throws IllegalStateException ohne WebGL 2 oder bei Shader-Fehlern
     */
    public WebGl2Renderer(JSObject canvas, Restored restore) {
        ShaderDialect dialect = ShaderDialect.GLSL_300_ES_WEBGL2;
        this.gl = create(canvas, dialect.apply(VERTEX), dialect.apply(FRAGMENT), restore);
        if (gl == null) {
            throw new IllegalStateException("WebGL 2 nicht verfügbar");
        }
        this.maxTextureSize = maxTexture(gl);
    }

    /** Rückruf nach {@code webglcontextrestored}. */
    @JSFunctor
    public interface Restored extends JSObject {
        /** Der Kontext ist wieder nutzbar. */
        void restored();
    }

    /**
     * Ob der Kontext gerade verloren ist.
     *
     * @return {@code true} zwischen Verlust und Wiederherstellung
     */
    public boolean contextLost() {
        return lost(gl);
    }

    /**
     * Größte Texturkante des Geräts.
     *
     * @return {@code MAX_TEXTURE_SIZE}
     */
    public int maxTextureSize() {
        return maxTextureSize;
    }

    /**
     * Zeichnet in ein Render-Target (Offscreen-Framebuffer, Ergebnis per {@code readPixels}).
     *
     * @param commands Befehle
     * @param target   Ziel; sein bisheriger Inhalt bleibt Untergrund
     * @throws IllegalStateException bei verlorenem Kontext
     */
    public void render(RenderCommandBuffer commands, RenderTarget target) {
        requireContext();
        byte[] before = target.toRgba8();
        Uint8Array pixels = new Uint8Array(before.length);
        for (int i = 0; i < before.length; i++) {
            pixels.set(i, (short) (before[i] & 0xFF));
        }
        beginOffscreen(gl, target.width(), target.height(), pixels);
        execute(commands);
        endOffscreen(gl, target.width(), target.height(), pixels);
        byte[] after = new byte[before.length];
        for (int i = 0; i < after.length; i++) {
            after[i] = (byte) pixels.get(i);
        }
        target.upload(after);
    }

    /**
     * Zeichnet direkt auf das Canvas.
     *
     * @param commands Befehle
     * @param width    Pufferbreite
     * @param height   Pufferhöhe
     * @throws IllegalStateException bei verlorenem Kontext
     */
    public void present(RenderCommandBuffer commands, int width, int height) {
        requireContext();
        beginScreen(gl, width, height);
        execute(commands);
    }

    private void requireContext() {
        if (lost(gl)) {
            throw new IllegalStateException("WebGL-Kontext verloren");
        }
    }

    private void execute(RenderCommandBuffer commands) {
        for (RenderCommandBuffer.Command command : commands.commands()) {
            switch (command) {
                case RenderCommandBuffer.Clear c -> clear(gl, c.r(), c.g(), c.b(), c.a());
                case RenderCommandBuffer.Viewport v -> viewport(gl, v.x(), v.y(), v.width(), v.height());
                case RenderCommandBuffer.Scissor s -> scissor(gl, s.enabled(), s.x(), s.y(), s.width(), s.height());
                case RenderCommandBuffer.Blend b -> blend(gl, b.mode() != RenderBlendMode.REPLACE,
                        b.mode() == RenderBlendMode.PREMULTIPLIED_ALPHA);
                case RenderCommandBuffer.DrawTriangles d -> draw(gl, toArray(d.vertices()), d.triangleCount());
            }
        }
    }

    private static Float32Array toArray(float[] data) {
        Float32Array array = new Float32Array(data.length);
        for (int i = 0; i < data.length; i++) {
            array.set(i, data[i]);
        }
        return array;
    }

    @JSBody(params = {"canvas", "vertex", "fragment", "restore"}, script = """
            const gl = canvas.getContext('webgl2', { alpha: false, antialias: false, depth: false,
              premultipliedAlpha: true, preserveDrawingBuffer: true });
            if (!gl) { return null; }
            const state = { gl: gl, lost: false };
            state.init = () => {
              const shader = (type, source) => {
                const s = gl.createShader(type);
                gl.shaderSource(s, source);
                gl.compileShader(s);
                if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) { throw new Error(gl.getShaderInfoLog(s)); }
                return s;
              };
              const program = gl.createProgram();
              gl.attachShader(program, shader(gl.VERTEX_SHADER, vertex));
              gl.attachShader(program, shader(gl.FRAGMENT_SHADER, fragment));
              gl.linkProgram(program);
              if (!gl.getProgramParameter(program, gl.LINK_STATUS)) { throw new Error(gl.getProgramInfoLog(program)); }
              gl.useProgram(program);
              state.vao = gl.createVertexArray();
              gl.bindVertexArray(state.vao);
              state.instances = gl.createBuffer();
              gl.bindBuffer(gl.ARRAY_BUFFER, state.instances);
              for (let i = 0; i < 6; i++) {
                gl.enableVertexAttribArray(i);
                gl.vertexAttribPointer(i, i % 2 ? 4 : 2, gl.FLOAT, false, 72, 24 * (i >> 1) + (i % 2 ? 8 : 0));
                gl.vertexAttribDivisor(i, 1);
              }
              const ubo = gl.createBuffer();
              gl.bindBuffer(gl.UNIFORM_BUFFER, ubo);
              gl.bufferData(gl.UNIFORM_BUFFER, new Float32Array([1, 1, 0, 0]), gl.STATIC_DRAW);
              gl.uniformBlockBinding(program, gl.getUniformBlockIndex(program, 'Frame'), 0);
              gl.bindBufferBase(gl.UNIFORM_BUFFER, 0, ubo);
              gl.disable(gl.DITHER);
            };
            canvas.addEventListener('webglcontextlost', e => { e.preventDefault(); state.lost = true; });
            canvas.addEventListener('webglcontextrestored', () => { state.init(); state.lost = false; restore(); });
            state.init();
            return state;""")
    private static native JSObject create(JSObject canvas, String vertex, String fragment, Restored restore);

    @JSBody(params = "state", script = "return state.lost || state.gl.isContextLost();")
    private static native boolean lost(JSObject state);

    @JSBody(params = "state", script = "return state.gl.getParameter(state.gl.MAX_TEXTURE_SIZE);")
    private static native int maxTexture(JSObject state);

    @JSBody(params = {"state", "width", "height", "pixels"}, script = """
            const gl = state.gl;
            state.texture = gl.createTexture();
            gl.bindTexture(gl.TEXTURE_2D, state.texture);
            gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
            state.fbo = gl.createFramebuffer();
            gl.bindFramebuffer(gl.FRAMEBUFFER, state.fbo);
            gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, state.texture, 0);
            gl.viewport(0, 0, width, height);
            gl.disable(gl.SCISSOR_TEST);
            gl.disable(gl.BLEND);""")
    private static native void beginOffscreen(JSObject state, int width, int height, Uint8Array pixels);

    @JSBody(params = {"state", "width", "height", "pixels"}, script = """
            const gl = state.gl;
            gl.readPixels(0, 0, width, height, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
            gl.bindFramebuffer(gl.FRAMEBUFFER, null);
            gl.deleteFramebuffer(state.fbo);
            gl.deleteTexture(state.texture);""")
    private static native void endOffscreen(JSObject state, int width, int height, Uint8Array pixels);

    @JSBody(params = {"state", "width", "height"}, script = """
            const gl = state.gl;
            gl.bindFramebuffer(gl.FRAMEBUFFER, null);
            gl.viewport(0, 0, width, height);
            gl.disable(gl.SCISSOR_TEST);
            gl.disable(gl.BLEND);""")
    private static native void beginScreen(JSObject state, int width, int height);

    @JSBody(params = {"state", "r", "g", "b", "a"}, script = """
            const gl = state.gl;
            const scissor = gl.isEnabled(gl.SCISSOR_TEST);
            gl.disable(gl.SCISSOR_TEST);
            gl.clearColor(r, g, b, a);
            gl.clear(gl.COLOR_BUFFER_BIT);
            if (scissor) { gl.enable(gl.SCISSOR_TEST); }""")
    private static native void clear(JSObject state, float r, float g, float b, float a);

    @JSBody(params = {"state", "x", "y", "width", "height"}, script = "state.gl.viewport(x, y, width, height);")
    private static native void viewport(JSObject state, int x, int y, int width, int height);

    @JSBody(params = {"state", "enabled", "x", "y", "width", "height"}, script = """
            const gl = state.gl;
            if (!enabled) { gl.disable(gl.SCISSOR_TEST); return; }
            gl.enable(gl.SCISSOR_TEST);
            gl.scissor(x, y, width, height);""")
    private static native void scissor(JSObject state, boolean enabled, int x, int y, int width, int height);

    @JSBody(params = {"state", "enabled", "premultiplied"}, script = """
            const gl = state.gl;
            if (!enabled) { gl.disable(gl.BLEND); return; }
            gl.enable(gl.BLEND);
            gl.blendFunc(gl.ONE, premultiplied ? gl.ONE_MINUS_SRC_ALPHA : gl.ONE);""")
    private static native void blend(JSObject state, boolean enabled, boolean premultiplied);

    @JSBody(params = {"state", "data", "triangles"}, script = """
            const gl = state.gl;
            gl.bindBuffer(gl.ARRAY_BUFFER, state.instances);
            gl.bufferData(gl.ARRAY_BUFFER, data, gl.STREAM_DRAW);
            gl.drawArraysInstanced(gl.TRIANGLES, 0, 3, triangles);""")
    private static native void draw(JSObject state, Float32Array data, int triangles);
}
