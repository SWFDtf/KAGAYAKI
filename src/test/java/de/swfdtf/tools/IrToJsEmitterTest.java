package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5340}: Testprogramme liefern in Node.js dieselben Ergebnisse wie auf der JVM. */
class IrToJsEmitterTest {

    private static byte[] emit(KagayakiIr.Module module) {
        return IrToJsEmitter.emit(module).getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void generatedProgramsAndEdgeCasesMatchTheJvm(@TempDir Path dir) throws Throwable {
        IrBackendHarness harness = new IrBackendHarness(dir, ".js");
        harness.addGenerated(1000, 0x5340L, IrToJsEmitterTest::emit);
        harness.addEdgeCases(IrToJsEmitterTest::emit);
        assertTrue(harness.size() > 3000, "Fälle: " + harness.size());
        harness.run(IrBackendHarness.JS_LOADER);
    }

    @Test
    void coroutineBuiltinsAreRejected() {
        KagayakiIr.Module module = IrLowering.lowerSource("c.vjava", """
                module c
                async def wait():
                    await sleep(1.0)
                """);
        assertThrows(UnsupportedOperationException.class, () -> IrToJsEmitter.emit(module));
        assertThrows(UnsupportedOperationException.class, () -> IrToWasmEmitter.emit(module));
    }
}
