package de.swfdtf.tools;

import de.swfdtf.graphics.PipelineBackend;
import de.swfdtf.graphics.ShaderTranspiler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pipeline-Fabrik des {@link ShaderHotReloader} für den {@link PipelineBackend}-SPI ({@code #4650}): übersetzt die
 * GLSL-Stufen mit dem {@link ShaderTranspiler} nach Vulkan-GLSL, validiert sie und lässt das Backend je Quelltext-Hash
 * eine Pipeline erzeugen. Ohne echtes Vulkan im Build (kein {@code lwjgl-vulkan}) läuft sie nur gegen headless
 * Backends wie {@code SimulatedPipelineCompiler}.
 */
public final class VulkanBackendPipelineFactory implements ShaderHotReloader.PipelineFactory<Long> {

    private final PipelineBackend backend;

    /**
     * Erzeugt die Fabrik.
     *
     * @param backend Backend, das {@code createPipeline}/{@code destroyPipeline} ausführt
     */
    public VulkanBackendPipelineFactory(PipelineBackend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    @Override
    public Long create(ShaderHotReloader.Program program) throws ShaderHotReloader.ShaderCompileException {
        List<ShaderTranspiler.StageSource> stages = new ArrayList<>();
        for (var entry : program.stages().entrySet()) {
            stages.add(new ShaderTranspiler.StageSource(program.name(), entry.getKey(), entry.getValue().glsl()));
        }
        List<ShaderTranspiler.CompiledStage> compiled;
        try {
            compiled = ShaderTranspiler.compile(new ShaderTranspiler.ProgramSource(program.name(), stages),
                    ShaderTranspiler.Target.VULKAN);
        } catch (IllegalArgumentException e) {
            throw new ShaderHotReloader.ShaderCompileException(e.getMessage(), null, 0);
        }
        List<String> errors = ShaderTranspiler.validate(compiled);
        if (!errors.isEmpty()) {
            throw new ShaderHotReloader.ShaderCompileException(String.join("; ", errors), null, 0);
        }
        StringBuilder key = new StringBuilder(program.name());
        for (ShaderTranspiler.CompiledStage stage : compiled) {
            key.append('|').append(stage.stage().extension()).append(':').append(stage.sha256());
        }
        return backend.createPipeline(key.toString());
    }

    @Override
    public void destroy(Long pipeline) {
        backend.destroyPipeline(pipeline);
    }
}
