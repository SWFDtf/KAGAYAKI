package de.swfdtf.tools;

import de.swfdtf.graphics.ShaderTranspiler;
import de.swfdtf.graphics.SimulatedPipelineCompiler;
import de.swfdtf.graphics.VkDebugMessenger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für den Shader-Hot-Reload ({@code #4650}) ohne GPU. */
class ShaderHotReloaderTest {

    @TempDir
    Path dir;

    /** Fabrik, die den Fragment-Text als „Pipeline“ verwendet und Fehler bei {@code ERROR} auslöst. */
    private static final class TextFactory implements ShaderHotReloader.PipelineFactory<String> {
        final List<String> destroyed = new CopyOnWriteArrayList<>();
        volatile long compileMillis;

        @Override
        public String create(ShaderHotReloader.Program program) throws ShaderHotReloader.ShaderCompileException {
            if (compileMillis > 0) {
                try {
                    Thread.sleep(compileMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            String fragment = program.glsl(ShaderTranspiler.Stage.FRAGMENT);
            String[] lines = fragment.split("\n");
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].contains("ERROR")) {
                    throw new ShaderHotReloader.ShaderCompileException("0:" + (i + 1) + ": Syntaxfehler",
                            ShaderTranspiler.Stage.FRAGMENT, i + 1);
                }
            }
            return fragment.strip();
        }

        @Override
        public void destroy(String pipeline) {
            destroyed.add(pipeline);
        }
    }

    private static void waitFor(java.util.function.BooleanSupplier condition, String what) throws InterruptedException {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Zeitüberschreitung: " + what);
            }
            Thread.sleep(2);
        }
    }

    private void write(String name, String text) throws IOException {
        Path temp = Files.createTempFile(dir, "w", ".tmp");
        Files.writeString(temp, text);
        Files.move(temp, dir.resolve(name), StandardCopyOption.ATOMIC_MOVE);
    }

    @Test
    void changedFileIsCompiledInTheBackgroundAndSwappedOnlyAfterFrameRetire() throws Exception {
        write("flat.vert", "void main() {}\n");
        write("flat.frag", "color red\n");
        TextFactory factory = new TextFactory();
        try (ShaderHotReloader<String> reloader = new ShaderHotReloader<>(dir, factory, null, 5)) {
            reloader.loadAll();
            reloader.start();
            assertEquals("color red", reloader.current("flat"));

            reloader.beginFrame(1);
            write("flat.frag", "color green\n");
            waitFor(() -> reloader.lastStagedNanos() > 0, "Neukompilierung");
            // bereitgestellt, aber noch nicht sichtbar: Frame 1 läuft noch mit der alten Pipeline
            assertEquals("color red", reloader.current("flat"));
            assertEquals(0, reloader.swapCount("flat"));
            reloader.beginFrame(2);
            reloader.frameRetired(1);
            assertEquals("color green", reloader.current("flat"));
            assertEquals(1, reloader.swapCount("flat"));
            // Frame 2 wurde nach dem Austausch begonnen; die alte Pipeline lebt, bis Frame 2 fertig ist
            assertEquals(List.of(), factory.destroyed);
            reloader.frameRetired(2);
            assertEquals(List.of("color red"), factory.destroyed);
        }
    }

    @Test
    void oldPipelineSurvivesUntilTheLastFrameThatCouldUseItIsRetired() throws Exception {
        write("p.vert", "v\n");
        write("p.frag", "one\n");
        TextFactory factory = new TextFactory();
        try (ShaderHotReloader<String> reloader = new ShaderHotReloader<>(dir, factory, null, 5)) {
            reloader.loadAll();
            reloader.start();
            for (long f = 1; f <= 3; f++) {
                reloader.beginFrame(f);
            }
            write("p.frag", "two\n");
            waitFor(() -> reloader.lastStagedNanos() > 0, "Neukompilierung");
            reloader.frameRetired(1);
            assertEquals("two", reloader.current("p"));
            assertEquals(List.of(), factory.destroyed, "Frames 2 und 3 verwenden die alte Pipeline noch");
            reloader.frameRetired(2);
            assertEquals(List.of(), factory.destroyed);
            reloader.frameRetired(3);
            assertEquals(List.of("one"), factory.destroyed);
        }
    }

    @Test
    void compileErrorKeepsTheOldPipelineShowsAProblemAndClearsOnFix() throws Exception {
        write("w.vert", "v\n");
        write("w.frag", "ok one\n");
        TextFactory factory = new TextFactory();
        List<VkDebugMessenger.ProblemEntry> reported = Collections.synchronizedList(new ArrayList<>());
        try (ShaderHotReloader<String> reloader = new ShaderHotReloader<>(dir, factory, reported::add, 5)) {
            reloader.loadAll();
            reloader.start();
            assertTrue(reloader.problems().isEmpty());

            write("w.frag", "line one\nERROR here\n");
            waitFor(() -> !reloader.problems().isEmpty(), "Problem");
            ShaderHotReloader.Problem problem = reloader.problems().get(0);
            assertEquals("w", problem.program());
            assertEquals("w.frag", problem.file());
            assertEquals(2, problem.line());
            assertTrue(problem.message().contains("Syntaxfehler"));
            assertEquals(1, reported.size());
            assertTrue(reported.get(0).text().startsWith("w.frag:2: "), reported.get(0).text());
            assertEquals(VkDebugMessenger.Severity.ERROR, reported.get(0).severity());
            reloader.beginFrame(1);
            reloader.frameRetired(1);
            assertEquals("ok one", reloader.current("w"), "alte Pipeline bleibt aktiv");
            assertEquals(0, reloader.swapCount("w"));

            write("w.frag", "ok two\n");
            waitFor(() -> reloader.problems().isEmpty(), "Problem verschwindet");
            waitFor(() -> reloader.lastStagedNanos() > 0, "Neukompilierung");
            reloader.beginFrame(2);
            reloader.frameRetired(2);
            assertEquals("ok two", reloader.current("w"));
        }
    }

    @Test
    void kagshaderSectionsAreParsedAndErrorsPointToTheFileLine() throws Exception {
        write("fx.kagshader", """
                // Kopf
                #stage vertex
                void main() {}
                #stage fragment
                color blue
                more
                ERROR
                """);
        TextFactory factory = new TextFactory();
        try (ShaderHotReloader<String> reloader = new ShaderHotReloader<>(dir, factory, null, 5)) {
            reloader.loadAll();
            assertNull(reloader.current("fx"));
            assertEquals(1, reloader.problems().size());
            ShaderHotReloader.Problem p = reloader.problems().get(0);
            assertEquals("fx.kagshader", p.file());
            // Fragment beginnt in Zeile 5, der Fehler steht in der dritten Fragment-Zeile ⇒ Dateizeile 7
            assertEquals(7, p.line());

            write("fx.kagshader", "#stage vertex\nv\n#stage fragment\ncolor blue\n");
            reloader.start();
            waitFor(() -> reloader.problems().isEmpty() && reloader.lastStagedNanos() > 0, "Reparatur");
            reloader.beginFrame(1);
            reloader.frameRetired(1);
            assertEquals("color blue", reloader.current("fx"));
        }
    }

    @Test
    void newFilesAreDiscoveredAndSavingIsDetectedWithinThreeHundredMilliseconds() throws Exception {
        write("a.vert", "v\n");
        write("a.frag", "A1\n");
        TextFactory factory = new TextFactory();
        factory.compileMillis = 20;
        try (ShaderHotReloader<String> reloader = new ShaderHotReloader<>(dir, factory, null, 5)) {
            reloader.loadAll();
            reloader.start();
            long best = Long.MAX_VALUE;
            for (int i = 0; i < 8; i++) {
                long before = reloader.lastStagedNanos();
                long t0 = System.nanoTime();
                write("a.frag", "A" + (i + 2) + "\n");
                waitFor(() -> reloader.lastStagedNanos() != before, "Neukompilierung");
                long staged = reloader.lastStagedNanos();
                best = Math.min(best, staged - t0);
                reloader.beginFrame(i);
                reloader.frameRetired(i);
            }
            System.out.printf(
                    "ShaderHotReload (ohne GPU): Speichern bis bereit %.1f ms (best of 8, 20 ms Kompilierung)%n",
                    best / 1e6);
            assertTrue(best < 300_000_000L, "dauerte " + best / 1e6 + " ms");

            write("b.vert", "v\n");
            write("b.frag", "B1\n");
            waitFor(() -> reloader.lastStagedNanos() > 0 && reloader.current("b") == null
                    && reloader.swapCount("b") == 0, "b erkannt");
            reloader.beginFrame(100);
            reloader.frameRetired(100);
            waitFor(() -> {
                reloader.frameRetired(101);
                return reloader.current("b") != null;
            }, "b aktiv");
            assertEquals("B1", reloader.current("b"));
        }
    }

    @Test
    void vulkanBackendSwapsPipelinesWithoutLeakingHandles() throws Exception {
        ShaderTranspiler.ProgramSource blit = ShaderTranspiler.engineCoreShaders().stream()
                .filter(p -> p.name().equals("blit")).findFirst().orElseThrow();
        for (ShaderTranspiler.StageSource s : blit.stages()) {
            Files.writeString(dir.resolve("blit." + s.stage().extension()), s.glsl());
        }
        SimulatedPipelineCompiler backend = new SimulatedPipelineCompiler("0123456789abcdef0123456789abcdef", "1.0",
                true, 1_000L);
        VulkanBackendPipelineFactory factory = new VulkanBackendPipelineFactory(backend);
        try (ShaderHotReloader<Long> reloader = new ShaderHotReloader<>(dir, factory, null, 5)) {
            reloader.loadAll();
            reloader.start();
            long first = reloader.current("blit");
            assertEquals(1, backend.liveCount());

            Path frag = dir.resolve("blit.frag");
            Files.writeString(frag, Files.readString(frag) + "\n// geändert\n");
            waitFor(() -> reloader.lastStagedNanos() > 0, "Vulkan-Neukompilierung");
            reloader.beginFrame(1);
            reloader.frameRetired(1);
            long second = reloader.current("blit");
            assertFalse(first == second);
            reloader.beginFrame(2);
            reloader.frameRetired(2);
            assertEquals(1, backend.liveCount(), "alte Pipeline zerstört");

            Files.writeString(frag, "void main( {");
            waitFor(() -> !reloader.problems().isEmpty(), "Vulkan-Fehler");
            assertEquals(second, reloader.current("blit"));
            assertNotNull(reloader.problems().get(0).message());
            assertEquals(1, backend.liveCount());
        }
        assertEquals(0, backend.liveCount(), "close() zerstört alles");
    }
}
