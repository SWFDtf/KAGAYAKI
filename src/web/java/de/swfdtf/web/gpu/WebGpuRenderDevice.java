package de.swfdtf.web.gpu;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.ShaderDialect;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Uint8Array;

/**
 * {@link RenderDevice} auf WebGPU ({@code #5514}): WGSL-Shader, explizites Bind-Group-Layout, je Blend-Modus eine
 * Pipeline. Zeilen und Rechtecke zählen wie bei OpenGL von unten. Anforderung des Geräts und Zurücklesen sind
 * asynchron und halten den aufrufenden TeaVM-Thread an; Aufrufe deshalb nur aus {@code main} oder eigenen Threads,
 * nicht aus JS-Rückrufen.
 */
public final class WebGpuRenderDevice implements RenderDevice {

    private static final String WGSL = """
            struct Frame { transform: vec4f };
            @group(0) @binding(0) var<uniform> frame: Frame;
            struct Varying { @builtin(position) position: vec4f, @location(0) color: vec4f };
            @vertex fn vs(@location(0) p: vec2f, @location(1) c: vec4f) -> Varying {
              let q = p * frame.transform.xy + frame.transform.zw;
              // y gespiegelt: Texturzeile 0 ist die unterste Bildzeile wie bei OpenGL.
              return Varying(vec4f(q.x, -q.y, 0.0, 1.0), c);
            }
            @fragment fn fs(v: Varying) -> @location(0) vec4f {
              return v.color;
            }
            """;

    private static JSObject shared;

    /** Erzeugt das Gerät; Adapter und Gerät werden bei der ersten Benutzung angefordert. */
    public WebGpuRenderDevice() {
    }

    @Override
    public String backendName() {
        return "WEBGPU";
    }

    @Override
    public ShaderDialect shaderDialect() {
        return ShaderDialect.WGSL;
    }

    @Override
    public int maxTextureSize() {
        return maxTexture(device());
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return format == RenderTargetFormat.RGBA8;
    }

    /**
     * Beschreibung des verwendeten Adapters.
     *
     * @return Hersteller und Architektur laut Browser
     */
    public String adapterDescription() {
        return describe(device());
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        JSObject gpu = device();
        int width = target.width();
        int height = target.height();
        byte[] before = target.toRgba8();
        Uint8Array pixels = new Uint8Array(before.length);
        for (int i = 0; i < before.length; i++) {
            pixels.set(i, (short) (before[i] & 0xFF));
        }
        JSObject frame = begin(gpu, width, height, pixels);
        int[] viewport = {0, 0, width, height};
        int[] scissor = {0, 0, width, height};
        RenderBlendMode blend = RenderBlendMode.REPLACE;
        for (RenderCommandBuffer.Command command : commands.commands()) {
            switch (command) {
                case RenderCommandBuffer.Clear c -> clear(frame, c.r(), c.g(), c.b(), c.a());
                case RenderCommandBuffer.Viewport v -> viewport = new int[] {v.x(), v.y(), v.width(), v.height()};
                case RenderCommandBuffer.Scissor s -> scissor = s.enabled()
                        ? new int[] {s.x(), s.y(), s.width(), s.height()} : new int[] {0, 0, width, height};
                case RenderCommandBuffer.Blend b -> blend = b.mode();
                case RenderCommandBuffer.DrawTriangles d ->
                    draw(frame, d, viewport, scissor, blend.ordinal(), width, height);
            }
        }
        readBack(frame, pixels);
        byte[] after = new byte[before.length];
        for (int i = 0; i < after.length; i++) {
            after[i] = (byte) pixels.get(i);
        }
        target.upload(after);
    }

    // Der Viewport wird als Transformation umgesetzt: WebGPU verbietet Viewports außerhalb des Ziels. Geschnitten
    // wird auf Viewport, Scissor und Ziel, was dem Clipping von OpenGL entspricht.
    private static void draw(JSObject frame, RenderCommandBuffer.DrawTriangles triangles, int[] view, int[] cut,
                             int blend, int width, int height) {
        int left = Math.max(0, Math.max(view[0], cut[0]));
        int bottom = Math.max(0, Math.max(view[1], cut[1]));
        int right = Math.min(width, Math.min(view[0] + view[2], cut[0] + cut[2]));
        int top = Math.min(height, Math.min(view[1] + view[3], cut[1] + cut[3]));
        if (right <= left || top <= bottom) {
            return;
        }
        float[] vertices = triangles.vertices();
        Float32Array data = new Float32Array(vertices.length);
        for (int i = 0; i < vertices.length; i++) {
            data.set(i, vertices[i]);
        }
        float scaleX = (float) view[2] / width;
        float scaleY = (float) view[3] / height;
        draw(frame, data, blend, scaleX, scaleY, (2f * view[0] + view[2]) / width - 1,
                (2f * view[1] + view[3]) / height - 1, left, bottom, right - left, top - bottom);
    }

    private static JSObject device() {
        if (shared == null) {
            shared = requestDevice(WGSL);
        }
        return shared;
    }

    @JSFunctor
    private interface Opened extends JSObject {
        void done(String error, JSObject gpu);
    }

    @JSFunctor
    private interface Finished extends JSObject {
        void done(String error);
    }

    @Async
    private static native JSObject requestDevice(String wgsl);

    private static void requestDevice(String wgsl, AsyncCallback<JSObject> callback) {
        open(wgsl, (error, gpu) -> {
            if (error != null) {
                callback.error(new IllegalStateException("WebGPU nicht verfügbar: " + error));
            } else {
                callback.complete(gpu);
            }
        });
    }

    @Async
    private static native Boolean readBack(JSObject frame, Uint8Array pixels);

    private static void readBack(JSObject frame, Uint8Array pixels, AsyncCallback<Boolean> callback) {
        finish(frame, pixels, error -> {
            if (error != null) {
                callback.error(new IllegalStateException("WebGPU: " + error));
            } else {
                callback.complete(Boolean.TRUE);
            }
        });
    }

    // Reihenfolge der Pipelines = RenderBlendMode (per ordinal angesprochen).
    @JSBody(params = {"wgsl", "done"}, script = """
            (async () => {
              if (!navigator.gpu) { throw new Error('navigator.gpu fehlt'); }
              const adapter = await navigator.gpu.requestAdapter();
              if (!adapter) { throw new Error('kein Adapter'); }
              const device = await adapter.requestDevice();
              const layout = device.createBindGroupLayout({ entries: [
                { binding: 0, visibility: GPUShaderStage.VERTEX, buffer: { type: 'uniform' } }] });
              const module = device.createShaderModule({ code: wgsl });
              const add = { srcFactor: 'one', dstFactor: 'one' };
              const over = { srcFactor: 'one', dstFactor: 'one-minus-src-alpha' };
              const modes = { REPLACE: null, PREMULTIPLIED_ALPHA: over, ADDITIVE: add };
              const pipelineLayout = device.createPipelineLayout({ bindGroupLayouts: [layout] });
              const pipelines = {};
              for (const [name, factors] of Object.entries(modes)) {
                pipelines[name] = device.createRenderPipeline({ layout: pipelineLayout,
                  vertex: { module: module, entryPoint: 'vs', buffers: [{ arrayStride: 24, attributes: [
                    { shaderLocation: 0, offset: 0, format: 'float32x2' },
                    { shaderLocation: 1, offset: 8, format: 'float32x4' }] }] },
                  fragment: { module: module, entryPoint: 'fs', targets: [{ format: 'rgba8unorm',
                    blend: factors ? { color: factors, alpha: factors } : undefined }] } });
              }
              done(null, { device: device, layout: layout, pipelines: pipelines,
                info: (adapter.info ? adapter.info.vendor + ' ' + adapter.info.architecture : 'unbekannt') });
            })().catch(e => done(String(e), null));""")
    private static native void open(String wgsl, Opened done);

    @JSBody(params = "gpu", script = "return gpu.device.limits.maxTextureDimension2D;")
    private static native int maxTexture(JSObject gpu);

    @JSBody(params = "gpu", script = "return gpu.info;")
    private static native String describe(JSObject gpu);

    @JSBody(params = {"gpu", "width", "height", "pixels"}, script = """
            const device = gpu.device;
            device.pushErrorScope('validation');
            const texture = device.createTexture({ size: [width, height], format: 'rgba8unorm',
              usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.COPY_SRC | GPUTextureUsage.COPY_DST });
            device.queue.writeTexture({ texture: texture }, pixels, { bytesPerRow: width * 4 }, [width, height]);
            return { gpu: gpu, texture: texture, width: width, height: height, pass: null, buffers: [],
              encoder: device.createCommandEncoder() };""")
    private static native JSObject begin(JSObject gpu, int width, int height, Uint8Array pixels);

    @JSBody(params = {"frame", "r", "g", "b", "a"}, script = """
            if (frame.pass) { frame.pass.end(); }
            frame.pass = frame.encoder.beginRenderPass({ colorAttachments: [{ view: frame.texture.createView(),
              loadOp: 'clear', clearValue: [r, g, b, a], storeOp: 'store' }] });""")
    private static native void clear(JSObject frame, float r, float g, float b, float a);

    @JSBody(params = {"frame", "data", "blend", "sx", "sy", "tx", "ty", "x", "y", "width", "height"}, script = """
            const device = frame.gpu.device;
            if (!frame.pass) {
              frame.pass = frame.encoder.beginRenderPass({ colorAttachments: [{ view: frame.texture.createView(),
                loadOp: 'load', storeOp: 'store' }] });
            }
            const upload = (values, usage) => {
              const buffer = device.createBuffer({ size: values.byteLength, usage: usage | GPUBufferUsage.COPY_DST });
              device.queue.writeBuffer(buffer, 0, values);
              frame.buffers.push(buffer);
              return buffer;
            };
            const uniform = upload(new Float32Array([sx, sy, tx, ty]), GPUBufferUsage.UNIFORM);
            const group = device.createBindGroup({ layout: frame.gpu.layout,
              entries: [{ binding: 0, resource: { buffer: uniform } }] });
            frame.pass.setPipeline(frame.gpu.pipelines[['REPLACE', 'PREMULTIPLIED_ALPHA', 'ADDITIVE'][blend]]);
            frame.pass.setBindGroup(0, group);
            frame.pass.setVertexBuffer(0, upload(data, GPUBufferUsage.VERTEX));
            frame.pass.setScissorRect(x, y, width, height);
            frame.pass.draw(data.length / 6);""")
    private static native void draw(JSObject frame, Float32Array data, int blend, float sx, float sy, float tx,
                                    float ty, int x, int y, int width, int height);

    @JSBody(params = {"frame", "pixels", "done"}, script = """
            const device = frame.gpu.device;
            const row = frame.width * 4;
            const padded = Math.ceil(row / 256) * 256;
            if (frame.pass) { frame.pass.end(); }
            const read = device.createBuffer({ size: padded * frame.height,
              usage: GPUBufferUsage.COPY_DST | GPUBufferUsage.MAP_READ });
            frame.encoder.copyTextureToBuffer({ texture: frame.texture }, { buffer: read, bytesPerRow: padded },
              [frame.width, frame.height]);
            device.queue.submit([frame.encoder.finish()]);
            (async () => {
              const error = await device.popErrorScope();
              if (error) { throw new Error(error.message); }
              await read.mapAsync(GPUMapMode.READ);
              const mapped = new Uint8Array(read.getMappedRange());
              for (let y = 0; y < frame.height; y++) {
                pixels.set(mapped.subarray(y * padded, y * padded + row), y * row);
              }
              read.destroy();
              frame.texture.destroy();
              frame.buffers.forEach(b => b.destroy());
              done(null);
            })().catch(e => done(String(e)));""")
    private static native void finish(JSObject frame, Uint8Array pixels, Finished done);
}
