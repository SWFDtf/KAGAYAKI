package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests für {@link PortableBinaryWriter} und {@link PortableBinaryReader} ({@code #5448}).
 */
class PortableBinaryWriterTest {

    /**
     * Byteabbild von {@link PortableSaveSample#write()} laut Formatspezifikation. Identisch erzeugt auf aarch64
     * (Apple M3, JDK 21) und x86_64 (Temurin 8 unter Rosetta); CI prüft es zusätzlich auf Linux-x86_64.
     */
    private static final String GOLDEN_HEX = "4b504231010003000d006b61676179616b692e736176657b8435d79a010000"
            + "270000004b61706974656c203320e2809320446572205370696567656c20e29ca820e799bde99baae5a7abd6ffffffe8fd"
            + "c7cfffffffffcdcccc3d182d4454fb2109400000c07f000000000000008001ff8004000000010203fe0000000000000080"
            + "6211eced";

    private static final Path WRITER_SOURCE = Path.of("src/main/java/de/swfdtf/core/PortableBinaryWriter.java");
    private static final Path READER_SOURCE = Path.of("src/main/java/de/swfdtf/core/PortableBinaryReader.java");
    private static final Path SAMPLE_SOURCE = Path.of("src/test/java/de/swfdtf/core/PortableSaveSample.java");

    @Test
    void sampleSaveMatchesGoldenLittleEndianLayout() {
        byte[] bytes = PortableSaveSample.write();
        assertEquals(GOLDEN_HEX, HexFormat.of().formatHex(bytes));
        // Header: "KPB1", Format 1, Schema 3, Taglänge 13 — alles Little-Endian
        assertEquals("KPB1", new String(bytes, 0, 4, StandardCharsets.US_ASCII));
        assertArrayEquals(new byte[] {1, 0, 3, 0, 13, 0}, Arrays.copyOfRange(bytes, 4, 10));
    }

    @Test
    void readerRestoresEveryField() {
        PortableBinaryReader r = new PortableBinaryReader(HexFormat.of().parseHex(GOLDEN_HEX));
        assertEquals(1, r.formatVersion());
        assertEquals(3, r.schemaVersion());
        assertEquals("kagayaki.save", r.schemaTag());
        assertEquals(1_764_547_200_123L, r.readI64());
        assertEquals("Kapitel 3 – Der Spiegel ✨ 白雪姫", r.readString());
        assertEquals(-42, r.readI32());
        assertEquals(65_000, r.readU16());
        assertEquals((short) -12_345, r.readI16());
        assertEquals(0xFFFFFFFFL, r.readU32());
        assertEquals(0.1f, r.readF32());
        assertEquals(Math.PI, r.readF64());
        assertTrue(Float.isNaN(r.readF32()));
        assertEquals(Double.doubleToRawLongBits(-0.0), Double.doubleToRawLongBits(r.readF64()));
        assertTrue(r.readBool());
        assertEquals(255, r.readU8());
        assertEquals((byte) -128, r.readI8());
        assertArrayEquals(new byte[] {1, 2, 3, (byte) 0xFE}, r.readBytes());
        assertEquals(Long.MIN_VALUE, r.readI64());
        assertEquals(0, r.remaining());
        assertThrows(SaveCorruptionException.class, r::readU8);
    }

    @Test
    void corruptOrForeignRecordsAreRejected() {
        byte[] bytes = PortableSaveSample.write();
        byte[] flipped = bytes.clone();
        flipped[20] ^= 0x01;
        assertThrows(SaveCorruptionException.class, () -> new PortableBinaryReader(flipped));
        assertThrows(SaveCorruptionException.class,
                () -> new PortableBinaryReader(Arrays.copyOf(bytes, bytes.length - 1)));
        assertThrows(SaveCorruptionException.class, () -> new PortableBinaryReader(new byte[3]));
        PortableBinaryWriter future = new PortableBinaryWriter("x", 1);
        byte[] futureBytes = future.toByteArray();
        futureBytes[4] = 2; // Formatversion 2 (CRC neu berechnen)
        CRC32 crc = new CRC32();
        crc.update(futureBytes, 0, futureBytes.length - 4);
        for (int i = 0; i < 4; i++) {
            futureBytes[futureBytes.length - 4 + i] = (byte) (crc.getValue() >>> (8 * i));
        }
        assertThrows(SaveCorruptionException.class, () -> new PortableBinaryReader(futureBytes));
        assertThrows(IllegalArgumentException.class, () -> new PortableBinaryWriter("x", 1).writeU16(70_000));
    }

    /**
     * Akzeptanz {@code #5448}, Teil x86_64 → ARM64: Der Referenz-Spielstand wird von einer echten x86_64-JVM
     * (Rosetta) aus derselben Writer-Quelle geschrieben und auf dieser ARM64-JVM byte-identisch geladen.
     *
     * @param dir temporäres Arbeitsverzeichnis
     * @throws Exception bei Übersetzungs- oder Prozessfehlern
     */
    @Test
    void saveWrittenOnX86LoadsByteIdenticalOnArm64(@TempDir Path dir) throws Exception {
        String hostArch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        assumeTrue(hostArch.equals("aarch64") || hostArch.equals("arm64"), "Host ist nicht ARM64: " + hostArch);
        Optional<Path> foreignJava = findX86Java();
        assumeTrue(foreignJava.isPresent(), "Keine x86_64-JVM installiert");
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        assumeTrue(javac != null, "Kein JDK-Compiler verfügbar");

        Path classes = Files.createDirectories(dir.resolve("classes"));
        int rc = javac.run(null, null, null, "--release", "8", "-Xlint:-options", "-d", classes.toString(),
                WRITER_SOURCE.toString(), SAMPLE_SOURCE.toString());
        assertEquals(0, rc, "javac --release 8");

        Path saveFile = dir.resolve("x86.ksav");
        Process process = new ProcessBuilder(foreignJava.get().toString(), "-cp", classes.toString(),
                "de.swfdtf.core.PortableSaveSample", saveFile.toString())
                .redirectErrorStream(true).start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "x86_64-JVM antwortet nicht");
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), output);
        assertTrue(output.contains("os.arch=x86_64") || output.contains("os.arch=amd64"), output);

        byte[] x86Bytes = Files.readAllBytes(saveFile);
        assertArrayEquals(PortableSaveSample.write(), x86Bytes, "x86_64- und ARM64-Abbild unterscheiden sich");
        PortableBinaryReader reader = new PortableBinaryReader(x86Bytes);
        assertEquals("kagayaki.save", reader.schemaTag());
        assertEquals(1_764_547_200_123L, reader.readI64());
        System.out.printf("PORTABLE #5448: x86_64 (%s) → %s, %d Byte identisch%n",
                foreignJava.get(), hostArch, x86Bytes.length);
    }

    /**
     * Akzeptanz {@code #5448}, Teil WASM (statisch): Writer und Reader enthalten keine API, die ein TeaVM-/WASM-Build
     * nicht direkt übersetzen kann. Ein echter WASM-Lauf ist ohne TeaVM-Toolchain nicht möglich.
     *
     * @throws IOException bei Lesefehlern
     */
    @Test
    void writerAndReaderAreDirectlyPortableToWebAssembly() throws IOException {
        WebAssemblyFeasibilityAnalyzer.FeasibilityReport report =
                WebAssemblyFeasibilityAnalyzer.analyzeRepository(Path.of(""));
        List<WebAssemblyFeasibilityAnalyzer.DependencyFinding> findings = new ArrayList<>();
        findings.addAll(report.nonLwjglBlockers());
        findings.addAll(report.lwjglFindings());
        assertFalse(findings.stream().anyMatch(f -> f.relativeFile().endsWith("/PortableBinaryWriter.java")
                || f.relativeFile().endsWith("/PortableBinaryReader.java")), findings::toString);
        for (Path source : List.of(WRITER_SOURCE, READER_SOURCE)) {
            String text = Files.readString(source);
            for (String forbidden : List.of("import java.nio.ByteBuffer", "import java.nio.ByteOrder", "import sun.",
                    "import java.io.Object", "import java.lang.reflect", "import java.lang.foreign", "nativeOrder(")) {
                assertFalse(text.contains(forbidden), source + " nutzt " + forbidden);
            }
        }
    }

    private static Optional<Path> findX86Java() throws IOException {
        List<Path> roots = List.of(Path.of("/Library/Java/JavaVirtualMachines"),
                Path.of(System.getProperty("user.home"), "Library/Java/JavaVirtualMachines"));
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> jdks = Files.list(root)) {
                for (Path jdk : jdks.sorted().toList()) {
                    Path home = jdk.resolve("Contents/Home");
                    Path release = home.resolve("release");
                    Path java = home.resolve("bin/java");
                    if (Files.isRegularFile(release) && Files.isExecutable(java)) {
                        String text = Files.readString(release);
                        if (text.contains("OS_ARCH=\"x86_64\"") || text.contains("OS_ARCH=\"amd64\"")) {
                            return Optional.of(java);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }
}
