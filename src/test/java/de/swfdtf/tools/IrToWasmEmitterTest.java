package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5341}: Differential-Test gegen die JVM-Ausführung für 1000 generierte Programme. */
class IrToWasmEmitterTest {

    @Test
    void thousandGeneratedProgramsMatchTheJvm(@TempDir Path dir) throws Throwable {
        IrBackendHarness harness = new IrBackendHarness(dir, ".wasm");
        harness.addGenerated(1000, 0x5341L, IrToWasmEmitter::emit);
        harness.addEdgeCases(IrToWasmEmitter::emit);
        assertTrue(harness.size() > 3000, "Fälle: " + harness.size());
        harness.run(IrBackendHarness.WASM_LOADER);
    }

    @Test
    void optimisedProgramsStillMatchTheJvm(@TempDir Path dir) throws Throwable {
        IrBackendHarness harness = new IrBackendHarness(dir, ".wasm");
        harness.addGenerated(100, 0x9999L, m -> IrToWasmEmitter.emit(IrPassManager.standard().run(m).module()));
        harness.run(IrBackendHarness.WASM_LOADER);
    }
}
