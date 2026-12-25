package io.github.swfdtf.iosprobe;

import de.swfdtf.graphics.stage3d.Gl3;
import org.graalvm.nativeimage.PinnedObject;
import org.graalvm.nativeimage.UnmanagedMemory;
import org.graalvm.nativeimage.c.function.CFunction;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CFloatPointer;
import org.graalvm.nativeimage.c.type.CIntPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

/** {@link Gl3} ueber OpenGL ES 3.0; die Aufrufe liegen in {@code src/host/gl3.m}. Nur im Native Image nutzbar. */
final class IosGl3 implements Gl3 {

    private static final int LOG_SIZE = 4096;

    private Boolean floatTargets;

    @Override
    public String shaderHeader() {
        return "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\n";
    }

    @Override
    public boolean supportsFloatTargets() {
        if (floatTargets == null) {
            // GLES 3.0 garantiert RGBA16F nicht als Zeichenziel: einmal ausprobieren.
            int previous = currentFramebuffer();
            int texture = createTexture(1, 1, TextureFormat.RGBA16F, null, false, false);
            int framebuffer = kg_gl_framebuffer(texture, 0);
            floatTargets = framebuffer > 0;
            if (floatTargets) {
                deleteFramebuffer(framebuffer);
            }
            deleteTexture(texture);
            bindFramebuffer(previous);
        }
        return floatTargets;
    }

    @Override
    public int createProgram(String vertexBody, String fragmentBody) {
        CCharPointer log = UnmanagedMemory.malloc(LOG_SIZE);
        log.write(0, (byte) 0);
        try (var vertex = CTypeConversion.toCString(shaderHeader() + vertexBody);
             var fragment = CTypeConversion.toCString(shaderHeader() + fragmentBody)) {
            int program = kg_gl_program(vertex.get(), fragment.get(), log, LOG_SIZE);
            if (program == 0) {
                throw new IllegalStateException("Shader-Fehler: " + CTypeConversion.toJavaString(log));
            }
            return program;
        } finally {
            UnmanagedMemory.free(log);
        }
    }

    @Override
    public void deleteProgram(int program) {
        kg_gl_delete_program(program);
    }

    @Override
    public void useProgram(int program) {
        kg_gl_use_program(program);
    }

    @Override
    public int uniformLocation(int program, String name) {
        try (var text = CTypeConversion.toCString(name)) {
            return kg_gl_uniform_location(program, text.get());
        }
    }

    @Override
    public void uniform1i(int location, int value) {
        kg_gl_uniform1i(location, value);
    }

    @Override
    public void uniform1f(int location, float value) {
        kg_gl_uniform1f(location, value);
    }

    @Override
    public void uniform3fv(int location, float[] values) {
        try (PinnedObject pin = PinnedObject.create(values)) {
            kg_gl_uniform3fv(location, values.length / 3, pin.addressOfArrayElement(0));
        }
    }

    @Override
    public void uniform4fv(int location, float[] values) {
        try (PinnedObject pin = PinnedObject.create(values)) {
            kg_gl_uniform4fv(location, values.length / 4, pin.addressOfArrayElement(0));
        }
    }

    @Override
    public void uniformMatrix4fv(int location, float[] values) {
        try (PinnedObject pin = PinnedObject.create(values)) {
            kg_gl_uniform_matrix4(location, values.length / 16, pin.addressOfArrayElement(0));
        }
    }

    @Override
    public int createMesh(float[] vertices, int[] attributeSizes, int[] indices) {
        try (PinnedObject v = PinnedObject.create(vertices); PinnedObject s = PinnedObject.create(attributeSizes);
             PinnedObject i = PinnedObject.create(indices)) {
            return kg_gl_mesh(v.addressOfArrayElement(0), vertices.length, s.addressOfArrayElement(0),
                    attributeSizes.length, i.addressOfArrayElement(0), indices.length);
        }
    }

    @Override
    public void drawMesh(int mesh, int mode, int indexCount) {
        kg_gl_draw_mesh(mesh, mode, indexCount);
    }

    @Override
    public void deleteMesh(int mesh) {
        kg_gl_delete_mesh(mesh);
    }

    @Override
    public int createTexture(int width, int height, TextureFormat format, byte[] pixels, boolean repeat,
            boolean smooth) {
        if (pixels == null) {
            return kg_gl_texture(width, height, format.ordinal(), WordFactory.nullPointer(), repeat ? 1 : 0,
                    smooth ? 1 : 0);
        }
        try (PinnedObject pin = PinnedObject.create(pixels)) {
            return kg_gl_texture(width, height, format.ordinal(), pin.addressOfArrayElement(0), repeat ? 1 : 0,
                    smooth ? 1 : 0);
        }
    }

    @Override
    public void bindTexture(int unit, int texture) {
        kg_gl_bind_texture(unit, texture);
    }

    @Override
    public void deleteTexture(int texture) {
        kg_gl_delete_texture(texture);
    }

    @Override
    public int createFramebuffer(int colorTexture, int depthTexture) {
        int framebuffer = kg_gl_framebuffer(colorTexture, depthTexture);
        if (framebuffer <= 0) {
            throw new IllegalStateException("Zeichenziel unvollstaendig: " + -framebuffer);
        }
        return framebuffer;
    }

    @Override
    public void bindFramebuffer(int framebuffer) {
        kg_gl_bind_framebuffer(framebuffer);
    }

    @Override
    public int currentFramebuffer() {
        return kg_gl_current_framebuffer();
    }

    @Override
    public void deleteFramebuffer(int framebuffer) {
        kg_gl_delete_framebuffer(framebuffer);
    }

    @Override
    public void viewport(int x, int y, int width, int height) {
        kg_gl_viewport(x, y, width, height);
    }

    @Override
    public int[] currentViewport() {
        int[] box = new int[4];
        try (PinnedObject pin = PinnedObject.create(box)) {
            kg_gl_current_viewport(pin.addressOfArrayElement(0));
        }
        return box;
    }

    @Override
    public void clear(int mask, float red, float green, float blue, float alpha) {
        kg_gl_clear(mask, red, green, blue, alpha);
    }

    @Override
    public void setEnabled(int capability, boolean enabled) {
        kg_gl_enable(capability, enabled ? 1 : 0);
    }

    @Override
    public void blendFunc(int source, int destination) {
        kg_gl_blend_func(source, destination);
    }

    @Override
    public void depthMask(boolean write) {
        kg_gl_depth_mask(write ? 1 : 0);
    }

    @Override
    public Runnable saveState() {
        int handle = kg_gl_save();
        return () -> kg_gl_restore(handle);
    }

    @CFunction("kg_gl_program")
    private static native int kg_gl_program(CCharPointer vertex, CCharPointer fragment, CCharPointer log, int size);

    @CFunction("kg_gl_delete_program")
    private static native void kg_gl_delete_program(int program);

    @CFunction("kg_gl_use_program")
    private static native void kg_gl_use_program(int program);

    @CFunction("kg_gl_uniform_location")
    private static native int kg_gl_uniform_location(int program, CCharPointer name);

    @CFunction("kg_gl_uniform1i")
    private static native void kg_gl_uniform1i(int location, int value);

    @CFunction("kg_gl_uniform1f")
    private static native void kg_gl_uniform1f(int location, float value);

    @CFunction("kg_gl_uniform3fv")
    private static native void kg_gl_uniform3fv(int location, int count, CFloatPointer values);

    @CFunction("kg_gl_uniform4fv")
    private static native void kg_gl_uniform4fv(int location, int count, CFloatPointer values);

    @CFunction("kg_gl_uniform_matrix4")
    private static native void kg_gl_uniform_matrix4(int location, int count, CFloatPointer values);

    @CFunction("kg_gl_mesh")
    private static native int kg_gl_mesh(CFloatPointer vertices, int vertexCount, CIntPointer sizes, int attributes,
            CIntPointer indices, int indexCount);

    @CFunction("kg_gl_draw_mesh")
    private static native void kg_gl_draw_mesh(int mesh, int mode, int count);

    @CFunction("kg_gl_delete_mesh")
    private static native void kg_gl_delete_mesh(int mesh);

    @CFunction("kg_gl_texture")
    private static native int kg_gl_texture(int width, int height, int format, CCharPointer pixels, int repeat,
            int smooth);

    @CFunction("kg_gl_bind_texture")
    private static native void kg_gl_bind_texture(int unit, int texture);

    @CFunction("kg_gl_delete_texture")
    private static native void kg_gl_delete_texture(int texture);

    @CFunction("kg_gl_framebuffer")
    private static native int kg_gl_framebuffer(int color, int depth);

    @CFunction("kg_gl_bind_framebuffer")
    private static native void kg_gl_bind_framebuffer(int framebuffer);

    @CFunction("kg_gl_current_framebuffer")
    private static native int kg_gl_current_framebuffer();

    @CFunction("kg_gl_delete_framebuffer")
    private static native void kg_gl_delete_framebuffer(int framebuffer);

    @CFunction("kg_gl_viewport")
    private static native void kg_gl_viewport(int x, int y, int width, int height);

    @CFunction("kg_gl_current_viewport")
    private static native void kg_gl_current_viewport(CIntPointer box);

    @CFunction("kg_gl_clear")
    private static native void kg_gl_clear(int mask, float red, float green, float blue, float alpha);

    @CFunction("kg_gl_enable")
    private static native void kg_gl_enable(int capability, int enabled);

    @CFunction("kg_gl_blend_func")
    private static native void kg_gl_blend_func(int source, int destination);

    @CFunction("kg_gl_depth_mask")
    private static native void kg_gl_depth_mask(int write);

    @CFunction("kg_gl_save")
    private static native int kg_gl_save();

    @CFunction("kg_gl_restore")
    private static native void kg_gl_restore(int handle);
}
