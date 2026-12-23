package de.swfdtf.graphics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Übersetzt nur tatsächlich angeforderte {@code #define}-Kombinationen nach SPIR-V und legt die Binaries dauerhaft
 * ab ({@code #1531}). Deaktivierte Features fehlen bereits im Präprozessor und hinterlassen keine Instruktionen.
 * Nicht thread-sicher.
 */
public final class ShaderVariantCache {

    /** SPIR-V-Übersetzer. */
    public interface Compiler {

        /**
         * Kennung für den Cache-Schlüssel (Werkzeug, Version, Optionen).
         *
         * @return Kennung
         */
        String id();

        /**
         * Übersetzt eine GLSL-Stufe.
         *
         * @param source Quelle
         * @param stage  {@code vert}, {@code frag} oder {@code comp}
         * @return SPIR-V-Bytes
         */
        byte[] compile(String source, String stage);
    }

    private final Path directory;
    private final Compiler compiler;
    private final Map<String, byte[]> memory = new HashMap<>();
    private int compileCount;

    /**
     * Erzeugt den Cache.
     *
     * @param directory Ablageverzeichnis
     * @param compiler  Übersetzer
     */
    public ShaderVariantCache(Path directory, Compiler compiler) {
        this.directory = directory;
        this.compiler = compiler;
    }

    /**
     * Liefert das SPIR-V einer Variante, aus Speicher, Platte oder durch Übersetzen.
     *
     * @param template Quelle mit {@code #version}-Zeile
     * @param stage    Shader-Stufe
     * @param features aktive Defines (nur Bezeichner)
     * @return SPIR-V-Bytes (Kopie)
     */
    public byte[] variant(String template, String stage, Set<String> features) {
        String source = specialize(template, features);
        String key = hash(compiler.id() + '\n' + stage + '\n' + source);
        byte[] cached = memory.get(key);
        if (cached == null) {
            Path file = directory.resolve(key + ".spv");
            try {
                cached = Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
                if (cached == null || !isSpirv(cached)) {
                    cached = compiler.compile(source, stage);
                    compileCount++;
                    Files.createDirectories(directory);
                    Path tmp = Files.createTempFile(directory, "variant", ".tmp");
                    Files.write(tmp, cached);
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            memory.put(key, cached);
        }
        return cached.clone();
    }

    /**
     * Zahl der tatsächlichen Übersetzungen dieser Instanz.
     *
     * @return Anzahl
     */
    public int compileCount() {
        return compileCount;
    }

    /**
     * Setzt die Defines (sortiert) hinter die {@code #version}-Zeile.
     *
     * @param template Quelle
     * @param features Defines
     * @return Variantenquelle
     */
    public static String specialize(String template, Set<String> features) {
        StringBuilder defines = new StringBuilder();
        for (String f : new TreeSet<>(features)) {
            if (!f.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                throw new IllegalArgumentException("Ungültiges Define: " + f);
            }
            defines.append("#define ").append(f).append(" 1\n");
        }
        int nl = template.indexOf('\n');
        if (!template.startsWith("#version") || nl < 0) {
            throw new IllegalArgumentException("Vorlage muss mit #version beginnen");
        }
        return template.substring(0, nl + 1) + defines + template.substring(nl + 1);
    }

    /**
     * Zählt die Instruktionen eines SPIR-V-Moduls (ohne 5-Wort-Kopf).
     *
     * @param spirv Modul
     * @return Anzahl
     * @throws IllegalArgumentException wenn das Modul beschädigt ist
     */
    public static int instructionCount(byte[] spirv) {
        if (!isSpirv(spirv)) {
            throw new IllegalArgumentException("Kein SPIR-V");
        }
        ByteBuffer words = ByteBuffer.wrap(spirv).order(ByteOrder.LITTLE_ENDIAN);
        int count = 0;
        for (int at = 20; at < spirv.length; count++) {
            int length = words.getInt(at) >>> 16;
            if (length == 0) {
                throw new IllegalArgumentException("Instruktion ohne Länge bei Byte " + at);
            }
            at += length * 4;
        }
        return count;
    }

    private static boolean isSpirv(byte[] data) {
        return data.length >= 20 && data.length % 4 == 0
                && ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(0) == 0x07230203;
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Übersetzer über das lokal installierte {@code glslc} (optimiert, Ziel Vulkan 1.0). */
    public static final class Glslc implements Compiler {

        private final String executable;

        /**
         * Erzeugt den Übersetzer.
         *
         * @param executable Pfad oder Name von {@code glslc}
         */
        public Glslc(String executable) {
            this.executable = executable;
        }

        @Override
        public String id() {
            return "glslc -O vulkan1.0 " + executable;
        }

        @Override
        public byte[] compile(String source, String stage) {
            try {
                Path dir = Files.createTempDirectory("glslc");
                Path in = dir.resolve("shader." + stage);
                Path out = dir.resolve("shader.spv");
                Path log = dir.resolve("log.txt");
                try {
                    Files.writeString(in, source);
                    Process p = new ProcessBuilder(executable, "-O", "--target-env=vulkan1.0",
                            "-fshader-stage=" + stage, "-o", out.toString(), in.toString())
                            .redirectErrorStream(true).redirectOutput(log.toFile()).start();
                    if (!p.waitFor(30, TimeUnit.SECONDS)) {
                        p.destroyForcibly();
                        throw new IllegalStateException("glslc Zeitüberschreitung");
                    }
                    if (p.exitValue() != 0) {
                        throw new IllegalStateException("glslc: " + Files.readString(log));
                    }
                    return Files.readAllBytes(out);
                } finally {
                    Files.deleteIfExists(in);
                    Files.deleteIfExists(out);
                    Files.deleteIfExists(log);
                    Files.delete(dir);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("glslc unterbrochen", e);
            }
        }
    }
}
