package de.swfdtf.graphics;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.shaderc.Shaderc;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.Objects;

/**
 * Übersetzt GLSL-450-Quelltext über {@code lwjgl-shaderc} in Vulkan-1.3-SPIR-V und erzeugt {@code VkShaderModule}s
 * ({@code #4623}, {@code #4627}, {@code #4634}).
 */
public final class VulkanShaderCompiler {

    /** Unterstützte Shader-Stufen. */
    public enum Stage {
        /** Vertex-Shader. */
        VERTEX(Shaderc.shaderc_glsl_vertex_shader),
        /** Fragment-Shader. */
        FRAGMENT(Shaderc.shaderc_glsl_fragment_shader),
        /** Compute-Shader. */
        COMPUTE(Shaderc.shaderc_glsl_compute_shader);

        private final int shadercKind;

        Stage(int shadercKind) {
            this.shadercKind = shadercKind;
        }
    }

    private VulkanShaderCompiler() {
    }

    /**
     * Kompiliert GLSL-Quelltext nach Vulkan-1.3-SPIR-V (mit Performance-Optimierung).
     *
     * @param source     GLSL-Quelltext
     * @param stage      Shader-Stufe
     * @param sourceName virtueller Dateiname für Fehlermeldungen
     * @return SPIR-V-Bytes (Länge ist ein Vielfaches von 4)
     * @throws IllegalStateException bei Kompilierfehler
     */
    public static byte[] compileGlsl(String source, Stage stage, String sourceName) {
        return compileGlsl(source, stage, sourceName, true);
    }

    /**
     * Kompiliert GLSL-Quelltext nach Vulkan-1.3-SPIR-V.
     *
     * @param source     GLSL-Quelltext
     * @param stage      Shader-Stufe
     * @param sourceName virtueller Dateiname für Fehlermeldungen
     * @param optimize   {@code true} für Performance-Optimierung, {@code false} für unoptimiertes SPIR-V
     * @return SPIR-V-Bytes (Länge ist ein Vielfaches von 4)
     * @throws IllegalStateException bei Kompilierfehler
     */
    public static byte[] compileGlsl(String source, Stage stage, String sourceName, boolean optimize) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(sourceName, "sourceName");
        long compiler = Shaderc.shaderc_compiler_initialize();
        if (compiler == 0L) {
            throw new IllegalStateException("shaderc_compiler_initialize fehlgeschlagen");
        }
        long options = 0L;
        long result = 0L;
        try {
            options = Shaderc.shaderc_compile_options_initialize();
            if (options == 0L) {
                throw new IllegalStateException("shaderc_compile_options_initialize fehlgeschlagen");
            }
            Shaderc.shaderc_compile_options_set_target_env(
                    options, Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_3);
            Shaderc.shaderc_compile_options_set_optimization_level(options,
                    optimize ? Shaderc.shaderc_optimization_level_performance
                            : Shaderc.shaderc_optimization_level_zero);
            result = Shaderc.shaderc_compile_into_spv(compiler, source, stage.shadercKind, sourceName, "main", options);
            if (result == 0L) {
                throw new IllegalStateException("shaderc_compile_into_spv lieferte NULL für " + sourceName);
            }
            int status = Shaderc.shaderc_result_get_compilation_status(result);
            if (status != Shaderc.shaderc_compilation_status_success) {
                String message = Shaderc.shaderc_result_get_error_message(result);
                throw new IllegalStateException("GLSL-Kompilierung fehlgeschlagen (" + sourceName + ", Status "
                        + status + "): " + message);
            }
            ByteBuffer spv = Shaderc.shaderc_result_get_bytes(result);
            if (spv == null || spv.remaining() == 0 || (spv.remaining() & 3) != 0) {
                throw new IllegalStateException("Ungültiges SPIR-V-Ergebnis für " + sourceName);
            }
            byte[] bytes = new byte[spv.remaining()];
            spv.get(bytes);
            return bytes;
        } finally {
            if (result != 0L) {
                Shaderc.shaderc_result_release(result);
            }
            if (options != 0L) {
                Shaderc.shaderc_compile_options_release(options);
            }
            Shaderc.shaderc_compiler_release(compiler);
        }
    }

    /**
     * Erzeugt ein {@code VkShaderModule} aus SPIR-V-Bytes.
     *
     * @param device logisches Vulkan-Gerät
     * @param spirv  SPIR-V-Bytes
     * @return Shader-Modul-Handle
     * @throws VulkanDriver.VulkanException bei Vulkan-Fehler
     */
    public static long createShaderModule(VkDevice device, byte[] spirv) {
        Objects.requireNonNull(device, "device");
        Objects.requireNonNull(spirv, "spirv");
        if (spirv.length == 0 || (spirv.length & 3) != 0) {
            throw new IllegalArgumentException("SPIR-V-Länge muss > 0 und durch 4 teilbar sein: " + spirv.length);
        }
        ByteBuffer code = MemoryUtil.memAlloc(spirv.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            code.put(spirv).flip();
            VkShaderModuleCreateInfo info = VkShaderModuleCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO)
                    .pCode(code);
            LongBuffer pModule = stack.mallocLong(1);
            int res = VK10.vkCreateShaderModule(device, info, null, pModule);
            if (res != VK10.VK_SUCCESS) {
                throw new VulkanDriver.VulkanException("vkCreateShaderModule fehlgeschlagen: VkResult=" + res);
            }
            return pModule.get(0);
        } finally {
            MemoryUtil.memFree(code);
        }
    }
}
