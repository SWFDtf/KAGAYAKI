package de.swfdtf.gpu;

import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.CallbackI;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;
import org.lwjgl.system.libffi.FFICIF;
import org.lwjgl.system.libffi.FFIType;
import org.lwjgl.system.libffi.LibFFI;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Zählt echte GL-Draw-Aufrufe: Die Funktionszeiger in der LWJGL-Tabelle des Kontexts werden durch Zähler ersetzt,
 * die an den Treiber weiterreichen. So zählen auch Aufrufe mit, von denen die Engine nichts weiß.
 */
final class GlDrawCallCounter implements AutoCloseable {

    private final PointerBuffer table;
    private final List<long[]> replaced = new ArrayList<>();
    private final List<Long> closures = new ArrayList<>();
    private int calls;

    GlDrawCallCounter() {
        GLCapabilities caps = GL.getCapabilities();
        try {
            Field field = GLCapabilities.class.getDeclaredField("addresses");
            field.setAccessible(true);
            table = (PointerBuffer) field.get(caps);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
        FFIType i = LibFFI.ffi_type_sint32;
        FFIType p = LibFFI.ffi_type_pointer;
        hook(caps.glDrawArrays, (fn, a) -> JNI.callV(arg(a, 0), arg(a, 1), arg(a, 2), fn), i, i, i);
        hook(caps.glDrawArraysInstanced,
                (fn, a) -> JNI.callV(arg(a, 0), arg(a, 1), arg(a, 2), arg(a, 3), fn), i, i, i, i);
        hook(caps.glDrawElements,
                (fn, a) -> JNI.callPV(arg(a, 0), arg(a, 1), arg(a, 2), pointer(a, 3), fn), i, i, i, p);
        hook(caps.glDrawElementsInstanced,
                (fn, a) -> JNI.callPV(arg(a, 0), arg(a, 1), arg(a, 2), pointer(a, 3), arg(a, 4), fn), i, i, i, p, i);
    }

    private static int arg(long args, int index) {
        return MemoryUtil.memGetInt(MemoryUtil.memGetAddress(args + (long) index * Pointer.POINTER_SIZE));
    }

    private static long pointer(long args, int index) {
        return MemoryUtil.memGetAddress(MemoryUtil.memGetAddress(args + (long) index * Pointer.POINTER_SIZE));
    }

    private void hook(long driver, BiConsumer<Long, Long> forward, FFIType... types) {
        FFICIF cif = org.lwjgl.system.APIUtil.apiCreateCIF(LibFFI.FFI_DEFAULT_ABI, LibFFI.ffi_type_void, types);
        long closure = new CallbackI() {
            @Override
            public FFICIF getCallInterface() {
                return cif;
            }

            @Override
            public void callback(long ret, long args) {
                calls++;
                forward.accept(driver, args);
            }
        }.address();
        closures.add(closure);
        for (int slot = 0; slot < table.capacity(); slot++) {
            if (table.get(slot) == driver) {
                table.put(slot, closure);
                replaced.add(new long[] {slot, driver});
            }
        }
    }

    int calls() {
        return calls;
    }

    void reset() {
        calls = 0;
    }

    @Override
    public void close() {
        replaced.forEach(entry -> table.put((int) entry[0], entry[1]));
        closures.forEach(org.lwjgl.system.Callback::free);
    }

}
