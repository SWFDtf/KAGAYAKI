package de.swfdtf.web.desk;

import org.teavm.jso.JSBody;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Int32Array;
import org.teavm.jso.typedarrays.Int8Array;

/**
 * WebGL 2 hinter dem LWJGL-Ersatz. Die Zahlen der GL-Namen sind Plätze in einer Objekttabelle ({@code window.kgl}).
 */
public final class WebGlBridge {

    private WebGlBridge() {
    }

    /**
     * Legt den Kontext der Leinwand an.
     *
     * @param canvasId ID der Leinwand
     * @return ob WebGL 2 verfügbar ist
     */
    @JSBody(params = "id", script = "var gl = document.getElementById(id).getContext('webgl2', "
            + "{alpha: false, antialias: false, preserveDrawingBuffer: true});"
            + "window.kgl = {gl: gl, o: [null], free: [], add: function (x) { var i = this.free.length "
            + "? this.free.pop() : this.o.length; this.o[i] = x; return i; }, "
            + "del: function (i) { if (i) { this.o[i] = null; this.free.push(i); } }};"
            + "return !!gl;")
    public static native boolean init(String canvasId);

    /** Neuer Puffername. */
    @JSBody(script = "return kgl.add(kgl.gl.createBuffer());")
    public static native int createBuffer();

    /** Neuer Texturname. */
    @JSBody(script = "return kgl.add(kgl.gl.createTexture());")
    public static native int createTexture();

    /** Neuer Framebuffer. */
    @JSBody(script = "return kgl.add(kgl.gl.createFramebuffer());")
    public static native int createFramebuffer();

    /** Neues Vertex-Array. */
    @JSBody(script = "return kgl.add(kgl.gl.createVertexArray());")
    public static native int createVertexArray();

    /** Neues Programm. */
    @JSBody(script = "return kgl.add(kgl.gl.createProgram());")
    public static native int createProgram();

    /** Neuer Shader. */
    @JSBody(params = "type", script = "return kgl.add(kgl.gl.createShader(type));")
    public static native int createShader(int type);

    /** Löscht einen Namen; {@code kind} ist der Rest des WebGL-Funktionsnamens. */
    @JSBody(params = {"kind", "id"}, script = "if (id) { kgl.gl['delete' + kind](kgl.o[id]); kgl.del(id); }")
    public static native void delete(String kind, int id);

    /** GL-Aufruf ohne Objekte mit bis zu 10 Zahlen. */
    @JSBody(params = {"name", "args"}, script = "kgl.gl[name].apply(kgl.gl, args);")
    public static native void call(String name, int[] args);

    /** GL-Aufruf mit einem Objekt als letztem Argument nach {@code target}. */
    @JSBody(params = {"name", "target", "id"}, script = "kgl.gl[name](target, kgl.o[id]);")
    public static native void bind(String name, int target, int id);

    /** GL-Aufruf mit nur einem Objekt. */
    @JSBody(params = {"name", "id"}, script = "kgl.gl[name](kgl.o[id]);")
    public static native void object(String name, int id);

    /** {@code attachShader}/{@code detachShader}. */
    @JSBody(params = {"name", "program", "shader"}, script = "kgl.gl[name](kgl.o[program], kgl.o[shader]);")
    public static native void shader(String name, int program, int shader);

    /** Quelltext. */
    @JSBody(params = {"id", "source"}, script = "kgl.gl.shaderSource(kgl.o[id], source);")
    public static native void shaderSource(int id, String source);

    /** Übersetzungs- oder Bindestatus. */
    @JSBody(params = {"program", "id", "name"}, script = "var v = program "
            + "? kgl.gl.getProgramParameter(kgl.o[id], name) : kgl.gl.getShaderParameter(kgl.o[id], name);"
            + "return Number(v);")
    public static native int status(boolean program, int id, int name);

    /** Meldungstext. */
    @JSBody(params = {"program", "id"}, script = "return (program ? kgl.gl.getProgramInfoLog(kgl.o[id]) "
            + ": kgl.gl.getShaderInfoLog(kgl.o[id])) || '';")
    public static native String infoLog(boolean program, int id);

    /** Ort einer Uniform, {@code -1} ohne. */
    @JSBody(params = {"program", "name"}, script = "var p = kgl.o[program]; p.kg = p.kg || {};"
            + "if (!(name in p.kg)) { var l = kgl.gl.getUniformLocation(p, name); p.kg[name] = l ? kgl.add(l) : -1; }"
            + "return p.kg[name];")
    public static native int uniformLocation(int program, String name);

    /** Skalare Uniform. */
    @JSBody(params = {"name", "location", "x", "y", "z", "w"}, script = "if (location < 0) return;"
            + "var l = kgl.o[location];"
            + "if (name === 'uniform1i') kgl.gl.uniform1i(l, x); else if (name === 'uniform1f') kgl.gl.uniform1f(l, x);"
            + "else if (name === 'uniform2f') kgl.gl.uniform2f(l, x, y); else kgl.gl.uniform4f(l, x, y, z, w);")
    public static native void uniform(String name, int location, float x, float y, float z, float w);

    /** Feld-Uniform. */
    @JSBody(params = {"name", "location", "values"}, script = "if (location >= 0) "
            + "kgl.gl[name](kgl.o[location], values);")
    public static native void uniformArray(String name, int location, Float32Array values);

    /** Matrix-Uniform. */
    @JSBody(params = {"location", "transpose", "values"}, script = "if (location >= 0) "
            + "kgl.gl.uniformMatrix4fv(kgl.o[location], transpose, values);")
    public static native void uniformMatrix(int location, boolean transpose, Float32Array values);

    /** Attributzeiger. */
    @JSBody(params = {"index", "size", "type", "normalized", "stride", "offset"}, script = "kgl.gl."
            + "vertexAttribPointer(index, size, type, normalized, stride, offset);")
    public static native void attribPointer(int index, int size, int type, boolean normalized, int stride,
                                            int offset);

    /** Pufferinhalt aus Gleitkommazahlen. */
    @JSBody(params = {"target", "data", "usage"}, script = "kgl.gl.bufferData(target, data, usage);")
    public static native void bufferData(int target, Float32Array data, int usage);

    /** Pufferinhalt aus Ganzzahlen. */
    @JSBody(params = {"target", "data", "usage"}, script = "kgl.gl.bufferData(target, data, usage);")
    public static native void bufferData(int target, Int32Array data, int usage);

    /** Neue Textur; {@code data == null} reserviert nur. */
    @JSBody(params = {"target", "level", "internal", "w", "h", "format", "type", "data"}, script = "var v = data;"
            + "if (v && type === 0x1406) v = new Float32Array(v.buffer, v.byteOffset, v.byteLength / 4);"
            + "else if (v && type === 0x1401) v = new Uint8Array(v.buffer, v.byteOffset, v.byteLength);"
            + "kgl.gl.texImage2D(target, level, internal, w, h, 0, format, type, v);")
    public static native void texImage(int target, int level, int internal, int w, int h, int format, int type,
                                       Int8Array data);

    /** Ausschnitt einer Textur. */
    @JSBody(params = {"target", "level", "x", "y", "w", "h", "format", "type", "data"}, script = "var v = data;"
            + "if (type === 0x1406) v = new Float32Array(v.buffer, v.byteOffset, v.byteLength / 4);"
            + "else v = new Uint8Array(v.buffer, v.byteOffset, v.byteLength);"
            + "kgl.gl.texSubImage2D(target, level, x, y, w, h, format, type, v);")
    public static native void texSubImage(int target, int level, int x, int y, int w, int h, int format, int type,
                                          Int8Array data);

    /** Liest RGBA-Bytes. */
    @JSBody(params = {"x", "y", "w", "h", "format", "type", "out"}, script = "kgl.gl.readPixels(x, y, w, h, "
            + "format, type, new Uint8Array(out.buffer, out.byteOffset, out.byteLength));")
    public static native void readPixels(int x, int y, int w, int h, int format, int type, Int8Array out);

    /** Ganzzahliger Zustand; bei Viereck-Werten das Element {@code index}. */
    @JSBody(params = {"name", "index"}, script = "var v = kgl.gl.getParameter(name);"
            + "if (v === null) return 0; if (typeof v === 'object') { if (v.length !== undefined) return v[index] | 0;"
            + "var i = kgl.o.indexOf(v); return i < 0 ? 0 : i; } return Number(v);")
    public static native int integer(int name, int index);

    /** Gleitkomma-Zustand. */
    @JSBody(params = {"name", "index"}, script = "var v = kgl.gl.getParameter(name);"
            + "return v.length !== undefined ? v[index] : v;")
    public static native float decimal(int name, int index);

    /** Ob eine Fähigkeit an ist. */
    @JSBody(params = "cap", script = "return kgl.gl.isEnabled(cap);")
    public static native boolean isEnabled(int cap);

    /** Zustand des Framebuffers. */
    @JSBody(params = "target", script = "return kgl.gl.checkFramebufferStatus(target);")
    public static native int framebufferStatus(int target);

    /** Textur an Framebuffer. */
    @JSBody(params = {"target", "attachment", "textarget", "texture", "level"}, script = "kgl.gl."
            + "framebufferTexture2D(target, attachment, textarget, kgl.o[texture], level);")
    public static native void framebufferTexture(int target, int attachment, int textarget, int texture, int level);

    /** Zeichenziel. */
    @JSBody(params = "buffer", script = "kgl.gl.drawBuffers([buffer]);")
    public static native void drawBuffers(int buffer);
}
