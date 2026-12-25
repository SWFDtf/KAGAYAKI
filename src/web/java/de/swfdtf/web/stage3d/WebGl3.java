package de.swfdtf.web.stage3d;

import de.swfdtf.graphics.stage3d.Gl3;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int32Array;
import org.teavm.jso.typedarrays.Int8Array;

/**
 * {@link Gl3} auf WebGL 2. Die Zahlen der Schnittstelle sind Plaetze in einer Objekttabelle im Kontext; den
 * veraenderbaren Zustand merkt sich die Klasse selbst, damit kein Aufruf je Bild auf den Treiber wartet. Der Kontext
 * gehoert allein der Buehne, deshalb stellt {@link #saveState()} nur Ziel und Ausschnitt wieder her.
 */
final class WebGl3 implements Gl3 {

    private final JSObject context;
    private int framebuffer;
    private int[] viewport;
    private Boolean floatTargets;

    /**
     * Holt den Kontext der Leinwand.
     *
     * @param canvas {@code HTMLCanvasElement}
     * @throws IllegalStateException ohne WebGL 2
     */
    WebGl3(JSObject canvas) {
        context = create(canvas);
        if (context == null) {
            throw new IllegalStateException("WebGL 2 nicht verfuegbar");
        }
        viewport = new int[] {0, 0, 1, 1};
    }

    /**
     * Name der Grafikkarte, fuer Messungen.
     *
     * @return {@code RENDERER}
     */
    String renderer() {
        return name(context);
    }

    @Override
    public String shaderHeader() {
        return "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\n";
    }

    @Override
    public boolean supportsFloatTargets() {
        if (floatTargets == null) {
            floatTargets = floats(context);
        }
        return floatTargets;
    }

    @Override
    public int createProgram(String vertexBody, String fragmentBody) {
        int program = program(context, shaderHeader() + vertexBody, shaderHeader() + fragmentBody);
        if (program == 0) {
            throw new IllegalStateException("Shader-Fehler: " + log(context));
        }
        return program;
    }

    @Override
    public void deleteProgram(int program) {
        deleteProgram(context, program);
    }

    @Override
    public void useProgram(int program) {
        useProgram(context, program);
    }

    @Override
    public int uniformLocation(int program, String name) {
        return location(context, program, name);
    }

    @Override
    public void uniform1i(int location, int value) {
        if (location >= 0) {
            uniform1i(context, location, value);
        }
    }

    @Override
    public void uniform1f(int location, float value) {
        if (location >= 0) {
            uniform1f(context, location, value);
        }
    }

    @Override
    public void uniform3fv(int location, float[] values) {
        if (location >= 0) {
            uniform3(context, location, Float32Array.copyFromJavaArray(values));
        }
    }

    @Override
    public void uniform4fv(int location, float[] values) {
        if (location >= 0) {
            uniform4(context, location, Float32Array.copyFromJavaArray(values));
        }
    }

    @Override
    public void uniformMatrix4fv(int location, float[] values) {
        if (location >= 0) {
            uniformMatrix(context, location, Float32Array.copyFromJavaArray(values));
        }
    }

    @Override
    public int createMesh(float[] vertices, int[] attributeSizes, int[] indices) {
        return mesh(context, Float32Array.copyFromJavaArray(vertices), Int32Array.copyFromJavaArray(attributeSizes),
                Int32Array.copyFromJavaArray(indices));
    }

    @Override
    public void drawMesh(int mesh, int mode, int indexCount) {
        draw(context, mesh, mode, indexCount);
    }

    @Override
    public void deleteMesh(int mesh) {
        deleteMesh(context, mesh);
    }

    @Override
    public int createTexture(int width, int height, TextureFormat format, byte[] pixels, boolean repeat,
                             boolean smooth) {
        Int8Array data = pixels == null ? null : Int8Array.copyFromJavaArray(pixels);
        return texture(context, width, height, format.ordinal(), data, repeat, smooth);
    }

    @Override
    public void bindTexture(int unit, int texture) {
        bindTexture(context, unit, texture);
    }

    @Override
    public void deleteTexture(int texture) {
        deleteTexture(context, texture);
    }

    @Override
    public int createFramebuffer(int colorTexture, int depthTexture) {
        int created = framebuffer(context, colorTexture, depthTexture);
        // Das Anlegen bindet; danach gilt wieder das gemerkte Ziel.
        bind(context, framebuffer);
        if (created == 0) {
            throw new IllegalStateException("Zeichenziel unvollstaendig");
        }
        return created;
    }

    @Override
    public void bindFramebuffer(int target) {
        framebuffer = target;
        bind(context, target);
    }

    @Override
    public int currentFramebuffer() {
        return framebuffer;
    }

    @Override
    public void deleteFramebuffer(int target) {
        deleteFramebuffer(context, target);
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        viewport = new int[] {x, y, width, height};
        viewport(context, x, y, width, height);
    }

    @Override
    public int[] currentViewport() {
        return viewport.clone();
    }

    @Override
    public void clear(int mask, float red, float green, float blue, float alpha) {
        clear(context, mask, red, green, blue, alpha);
    }

    @Override
    public void setEnabled(int capability, boolean enabled) {
        enable(context, capability, enabled);
    }

    @Override
    public void blendFunc(int source, int destination) {
        blend(context, source, destination);
    }

    @Override
    public void depthMask(boolean write) {
        depthMask(context, write);
    }

    @Override
    public Runnable saveState() {
        int target = framebuffer;
        int[] box = viewport.clone();
        return () -> {
            bindFramebuffer(target);
            viewport(box[0], box[1], box[2], box[3]);
        };
    }

    @JSBody(params = "canvas", script = """
            const gl = canvas.getContext('webgl2', { alpha: false, antialias: false, depth: false,
              preserveDrawingBuffer: true, powerPreference: 'high-performance' });
            if (!gl) { return null; }
            gl.disable(gl.DITHER);
            // Platz 0 bleibt frei: 0 bedeutet "keines".
            return { gl: gl, objects: [null], free: [], error: '',
              add(o) {
                const i = this.free.length ? this.free.pop() : this.objects.length;
                this.objects[i] = o;
                return i;
              },
              remove(i) { if (i > 0 && this.objects[i]) { this.objects[i] = null; this.free.push(i); } } };""")
    private static native JSObject create(JSObject canvas);

    @JSBody(params = "c", script = """
            const info = c.gl.getExtension('WEBGL_debug_renderer_info');
            return String(c.gl.getParameter(info ? info.UNMASKED_RENDERER_WEBGL : c.gl.RENDERER));""")
    private static native String name(JSObject c);

    @JSBody(params = "c", script = """
            if (!c.gl.getExtension('EXT_color_buffer_float') && !c.gl.getExtension('EXT_color_buffer_half_float')) {
              return false;
            }
            const gl = c.gl;
            const texture = gl.createTexture();
            gl.bindTexture(gl.TEXTURE_2D, texture);
            gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA16F, 1, 1, 0, gl.RGBA, gl.HALF_FLOAT, null);
            const target = gl.createFramebuffer();
            const before = gl.getParameter(gl.FRAMEBUFFER_BINDING);
            gl.bindFramebuffer(gl.FRAMEBUFFER, target);
            gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, texture, 0);
            const ok = gl.checkFramebufferStatus(gl.FRAMEBUFFER) === gl.FRAMEBUFFER_COMPLETE;
            gl.bindFramebuffer(gl.FRAMEBUFFER, before);
            gl.deleteFramebuffer(target);
            gl.deleteTexture(texture);
            return ok;""")
    private static native boolean floats(JSObject c);

    @JSBody(params = {"c", "vertex", "fragment"}, script = """
            const gl = c.gl;
            const shader = (type, source) => {
              const s = gl.createShader(type);
              gl.shaderSource(s, source);
              gl.compileShader(s);
              if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) { c.error = String(gl.getShaderInfoLog(s)); }
              return s;
            };
            const program = gl.createProgram();
            const v = shader(gl.VERTEX_SHADER, vertex);
            const f = shader(gl.FRAGMENT_SHADER, fragment);
            gl.attachShader(program, v);
            gl.attachShader(program, f);
            gl.linkProgram(program);
            gl.deleteShader(v);
            gl.deleteShader(f);
            if (!gl.getProgramParameter(program, gl.LINK_STATUS)) {
              c.error = c.error || String(gl.getProgramInfoLog(program));
              gl.deleteProgram(program);
              return 0;
            }
            return c.add(program);""")
    private static native int program(JSObject c, String vertex, String fragment);

    @JSBody(params = "c", script = "return c.error;")
    private static native String log(JSObject c);

    @JSBody(params = {"c", "program"}, script = "c.gl.deleteProgram(c.objects[program]); c.remove(program);")
    private static native void deleteProgram(JSObject c, int program);

    @JSBody(params = {"c", "program"}, script = "c.gl.useProgram(c.objects[program] || null);")
    private static native void useProgram(JSObject c, int program);

    @JSBody(params = {"c", "program", "name"}, script = """
            const location = c.gl.getUniformLocation(c.objects[program], name);
            return location ? c.add(location) : -1;""")
    private static native int location(JSObject c, int program, String name);

    @JSBody(params = {"c", "l", "value"}, script = "c.gl.uniform1i(c.objects[l], value);")
    private static native void uniform1i(JSObject c, int l, int value);

    @JSBody(params = {"c", "l", "value"}, script = "c.gl.uniform1f(c.objects[l], value);")
    private static native void uniform1f(JSObject c, int l, float value);

    @JSBody(params = {"c", "l", "values"}, script = "c.gl.uniform3fv(c.objects[l], values);")
    private static native void uniform3(JSObject c, int l, Float32Array values);

    @JSBody(params = {"c", "l", "values"}, script = "c.gl.uniform4fv(c.objects[l], values);")
    private static native void uniform4(JSObject c, int l, Float32Array values);

    @JSBody(params = {"c", "l", "values"}, script = "c.gl.uniformMatrix4fv(c.objects[l], false, values);")
    private static native void uniformMatrix(JSObject c, int l, Float32Array values);

    @JSBody(params = {"c", "vertices", "sizes", "indices"}, script = """
            const gl = c.gl;
            const mesh = { array: gl.createVertexArray(), vertices: gl.createBuffer(), indices: gl.createBuffer() };
            gl.bindVertexArray(mesh.array);
            gl.bindBuffer(gl.ARRAY_BUFFER, mesh.vertices);
            gl.bufferData(gl.ARRAY_BUFFER, vertices, gl.STATIC_DRAW);
            gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, mesh.indices);
            gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, new Uint32Array(indices.buffer, indices.byteOffset, indices.length),
              gl.STATIC_DRAW);
            let stride = 0;
            for (const size of sizes) { stride += size * 4; }
            let offset = 0;
            for (let i = 0; i < sizes.length; i++) {
              gl.enableVertexAttribArray(i);
              gl.vertexAttribPointer(i, sizes[i], gl.FLOAT, false, stride, offset);
              offset += sizes[i] * 4;
            }
            gl.bindVertexArray(null);
            return c.add(mesh);""")
    private static native int mesh(JSObject c, Float32Array vertices, Int32Array sizes, Int32Array indices);

    @JSBody(params = {"c", "mesh", "mode", "count"}, script = """
            c.gl.bindVertexArray(c.objects[mesh].array);
            c.gl.drawElements(mode, count, c.gl.UNSIGNED_INT, 0);""")
    private static native void draw(JSObject c, int mesh, int mode, int count);

    @JSBody(params = {"c", "mesh"}, script = """
            const m = c.objects[mesh];
            if (!m) { return; }
            c.gl.deleteVertexArray(m.array);
            c.gl.deleteBuffer(m.vertices);
            c.gl.deleteBuffer(m.indices);
            c.remove(mesh);""")
    private static native void deleteMesh(JSObject c, int mesh);

    @JSBody(params = {"c", "width", "height", "format", "pixels", "repeat", "smooth"}, script = """
            const gl = c.gl;
            const texture = gl.createTexture();
            gl.bindTexture(gl.TEXTURE_2D, texture);
            const internal = [gl.RGBA8, gl.RGBA16F, gl.DEPTH_COMPONENT24][format];
            const layout = format === 2 ? gl.DEPTH_COMPONENT : gl.RGBA;
            const type = [gl.UNSIGNED_BYTE, gl.HALF_FLOAT, gl.UNSIGNED_INT][format];
            const bytes = pixels === null ? null : new Uint8Array(pixels.buffer, pixels.byteOffset, pixels.length);
            gl.texImage2D(gl.TEXTURE_2D, 0, internal, width, height, 0, layout, type, bytes);
            const mipmaps = smooth && pixels !== null;
            const filter = smooth ? gl.LINEAR : gl.NEAREST;
            const wrap = repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE;
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, filter);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, mipmaps ? gl.LINEAR_MIPMAP_LINEAR : filter);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, wrap);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, wrap);
            if (mipmaps) { gl.generateMipmap(gl.TEXTURE_2D); }
            return c.add(texture);""")
    private static native int texture(JSObject c, int width, int height, int format, Int8Array pixels,
                                      boolean repeat, boolean smooth);

    @JSBody(params = {"c", "unit", "texture"}, script = """
            c.gl.activeTexture(c.gl.TEXTURE0 + unit);
            c.gl.bindTexture(c.gl.TEXTURE_2D, c.objects[texture] || null);""")
    private static native void bindTexture(JSObject c, int unit, int texture);

    @JSBody(params = {"c", "texture"}, script = "c.gl.deleteTexture(c.objects[texture]); c.remove(texture);")
    private static native void deleteTexture(JSObject c, int texture);

    @JSBody(params = {"c", "color", "depth"}, script = """
            const gl = c.gl;
            const target = gl.createFramebuffer();
            gl.bindFramebuffer(gl.FRAMEBUFFER, target);
            if (color) {
              gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, c.objects[color], 0);
            } else {
              gl.drawBuffers([gl.NONE]);
              gl.readBuffer(gl.NONE);
            }
            if (depth) {
              gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, c.objects[depth], 0);
            }
            if (gl.checkFramebufferStatus(gl.FRAMEBUFFER) !== gl.FRAMEBUFFER_COMPLETE) {
              gl.deleteFramebuffer(target);
              return 0;
            }
            return c.add(target);""")
    private static native int framebuffer(JSObject c, int color, int depth);

    @JSBody(params = {"c", "target"}, script = "c.gl.bindFramebuffer(c.gl.FRAMEBUFFER, c.objects[target] || null);")
    private static native void bind(JSObject c, int target);

    @JSBody(params = {"c", "target"}, script = "c.gl.deleteFramebuffer(c.objects[target]); c.remove(target);")
    private static native void deleteFramebuffer(JSObject c, int target);

    @JSBody(params = {"c", "x", "y", "width", "height"}, script = "c.gl.viewport(x, y, width, height);")
    private static native void viewport(JSObject c, int x, int y, int width, int height);

    @JSBody(params = {"c", "mask", "r", "g", "b", "a"}, script = "c.gl.clearColor(r, g, b, a); c.gl.clear(mask);")
    private static native void clear(JSObject c, int mask, float r, float g, float b, float a);

    @JSBody(params = {"c", "capability", "enabled"}, script = """
            if (enabled) { c.gl.enable(capability); } else { c.gl.disable(capability); }""")
    private static native void enable(JSObject c, int capability, boolean enabled);

    @JSBody(params = {"c", "source", "destination"}, script = "c.gl.blendFunc(source, destination);")
    private static native void blend(JSObject c, int source, int destination);

    @JSBody(params = {"c", "write"}, script = "c.gl.depthMask(write);")
    private static native void depthMask(JSObject c, boolean write);
}
