package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Headless-Referenz eines SPIR-V-Compilers ({@code #4641}): validiert nur die GLSL-Kopfzeile und zählt Module.
 * Es wird kein echtes SPIR-V erzeugt (kein {@code glslang}/{@code shaderc} im Build).
 */
public final class SimulatedSpirvCompiler implements SpecConstantVariantSet.ModuleCompiler {

    private final List<String> sources = new ArrayList<>();

    /** Erzeugt den Compiler. */
    public SimulatedSpirvCompiler() {
        // keine Initialisierung nötig
    }

    @Override
    public synchronized long compile(String shaderName, String glslSource) {
        if (!glslSource.startsWith("#version 450")) {
            throw new IllegalArgumentException("Vulkan-GLSL (#version 450) erwartet: " + shaderName);
        }
        sources.add(glslSource);
        return sources.size();
    }

    /**
     * Liefert die Zahl kompilierter Module.
     *
     * @return Anzahl der {@link #compile}-Aufrufe
     */
    public synchronized int moduleCount() {
        return sources.size();
    }

    /**
     * Liefert die Quelle eines Moduls.
     *
     * @param module Handle aus {@link #compile}
     * @return GLSL-Quelle
     */
    public synchronized String source(long module) {
        return sources.get((int) module - 1);
    }
}
