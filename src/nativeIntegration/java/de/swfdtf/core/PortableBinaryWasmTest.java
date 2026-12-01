package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.teavm.diagnostics.Problem;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.vm.TeaVMOptimizationLevel;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanz {@code #5448}, Teil WASM: Ein auf einer echten x86_64-JVM (Rosetta) geschriebener Spielstand wird in
 * einem echten WebAssembly-Build (TeaVM 0.17, Ziel {@code WEBASSEMBLY_GC}, ausgeführt von Node.js/V8) geladen und
 * byte-identisch wieder geschrieben; ebenso ist der im WASM-Build frisch geschriebene Referenz-Spielstand
 * byte-identisch zum x86_64- und zum ARM64-Abbild.
 */
class PortableBinaryWasmTest {

    private static Path workDir() throws Exception {
        Path dir = Path.of(System.getProperty("kagayaki.nativeWorkDir", "build/native-integration"), "wasm5448");
        return Files.createDirectories(dir);
    }

    private static Optional<Path> findNode() {
        for (String candidate : List.of("/usr/local/bin/node", "/opt/homebrew/bin/node", "/usr/bin/node")) {
            if (Files.isExecutable(Path.of(candidate))) {
                return Optional.of(Path.of(candidate));
            }
        }
        return Optional.empty();
    }

    /**
     * Schreibt den Referenz-Spielstand mit einer x86_64-JVM (aus derselben Writer-Quelle, {@code --release 8}).
     */
    private static byte[] writeOnX86(Path dir) throws Exception {
        Optional<Path> x86Java = PortableBinaryWriterTest.findX86Java();
        assumeTrue(x86Java.isPresent(), "Keine x86_64-JVM installiert");
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        Path classes = Files.createDirectories(dir.resolve("x86-classes"));
        int rc = javac.run(null, null, null, "--release", "8", "-Xlint:-options", "-d", classes.toString(),
                "src/main/java/de/swfdtf/core/PortableBinaryWriter.java",
                "src/test/java/de/swfdtf/core/PortableSaveSample.java");
        assertEquals(0, rc, "javac --release 8");
        Path save = dir.resolve("x86.ksav");
        Process process = new ProcessBuilder(x86Java.get().toString(), "-cp", classes.toString(),
                "de.swfdtf.core.PortableSaveSample", save.toString()).redirectErrorStream(true).start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "x86_64-JVM antwortet nicht");
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), out);
        assertTrue(out.contains("os.arch=x86_64") || out.contains("os.arch=amd64"), out);
        return Files.readAllBytes(save);
    }

    /** Übersetzt {@link PortableWasmProbe} samt Writer/Reader mit TeaVM nach WebAssembly (GC). */
    private static Path buildWasm(Path dir) throws Exception {
        Path target = Files.createDirectories(dir.resolve("wasm"));
        TeaVMTool tool = new TeaVMTool();
        tool.setTargetType(TeaVMTargetType.WEBASSEMBLY_GC);
        tool.setMainClass(PortableWasmProbe.class.getName());
        tool.setTargetDirectory(target.toFile());
        tool.setTargetFileName("portable.wasm");
        tool.setClassLoader(PortableWasmProbe.class.getClassLoader());
        tool.setObfuscated(false);
        tool.setOptimizationLevel(TeaVMOptimizationLevel.ADVANCED);
        tool.setIncremental(false);
        tool.generate();
        List<Problem> severe = tool.getProblemProvider().getSevereProblems();
        assertTrue(severe.isEmpty(), () -> "TeaVM-Fehler: " + severe.stream()
                .map(p -> p.getText() + " " + Arrays.toString(p.getParams()) + " @ " + p.getLocation())
                .toList());
        Path wasm = target.resolve("portable.wasm");
        assertTrue(Files.size(wasm) > 0, "kein WASM erzeugt");
        // Laufzeit-Lader aus teavm-core (wie vom TeaVM-Gradle-Plugin neben das Modul kopiert)
        Path runtime = target.resolve("portable.wasm-runtime.js");
        try (InputStream in = TeaVMTool.class.getClassLoader()
                .getResourceAsStream("org/teavm/backend/wasm/wasm-gc-runtime.js")) {
            assertTrue(in != null, "wasm-gc-runtime.js fehlt");
            Files.write(runtime, in.readAllBytes());
        }
        return wasm;
    }

    /**
     * Akzeptanz {@code #5448}: x86_64 → ARM64 → WASM byte-identisch.
     *
     * @throws Exception bei Build- oder Prozessfehlern
     */
    @Test
    void saveWrittenOnX86LoadsByteIdenticalInWasmBuild() throws Exception {
        Optional<Path> node = findNode();
        assumeTrue(node.isPresent(), "Node.js nicht installiert");
        Path dir = workDir();
        byte[] x86 = writeOnX86(dir);
        byte[] arm64 = PortableSaveSample.write();
        assertEquals(HexFormat.of().formatHex(arm64), HexFormat.of().formatHex(x86), "x86_64 ≠ ARM64");

        Path wasm = buildWasm(dir);
        Path runner = dir.resolve("run-portable.cjs");
        Files.writeString(runner, String.join("\n",
                "require(process.argv[2]);",
                "TeaVM.wasmGC.load(process.argv[3]).then(t => { t.exports.main([process.argv[4]]); })",
                "  .catch(e => { console.error(e); process.exit(3); });", ""));
        Process process = new ProcessBuilder(node.get().toString(), "--experimental-wasm-exnref", runner.toString(),
                wasm.resolveSibling("portable.wasm-runtime.js").toString(), wasm.toString(),
                HexFormat.of().formatHex(x86)).redirectErrorStream(true).start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "Node antwortet nicht");
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), out);

        String roundTrip = line(out, "ROUNDTRIP=");
        String sample = line(out, "SAMPLE=");
        String fields = line(out, "FIELDS=");
        String x86Hex = HexFormat.of().formatHex(x86);
        assertEquals(x86Hex, roundTrip, "WASM-Rundreise nicht byte-identisch");
        assertEquals(x86Hex, sample, "WASM-Neuschreiben nicht byte-identisch");
        assertEquals("kagayaki.save|1764547200123|Kapitel 3 – Der Spiegel ✨ 白雪姫|-42|"
                + Float.floatToIntBits(0.1f) + "|" + Double.doubleToLongBits(Math.PI), fields);
        System.out.printf("PORTABLE-WASM #5448: x86_64 → WASM (%s, %d Byte Modul) → %d Byte identisch, node %s%n",
                wasm.getFileName(), Files.size(wasm), x86.length, node.get());
    }

    private static String line(String output, String prefix) {
        return output.lines().filter(l -> l.startsWith(prefix)).map(l -> l.substring(prefix.length()))
                .findFirst().orElseThrow(() -> new AssertionError("Keine Zeile " + prefix + " in:\n" + output));
    }
}
