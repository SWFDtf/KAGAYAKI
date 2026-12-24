package de.swfdtf.core;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL41;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.zip.CRC32;

/**
 * Persistenter Cache für Shader-Programm-Binaries ({@code #5561}). Die Dateien liegen unter
 * {@code <root>/<SHA-256 des Treiber-Fingerprints>/<SHA-256 der Quellen>.bin}. Beim ersten Zugriff werden die
 * Verzeichnisse anderer Fingerprints (Treiberupdate, andere GPU) gelöscht. Beschädigte oder vom Treiber abgelehnte
 * Binaries führen zur Neuübersetzung. Treiber ohne Binärformate übersetzen stets. Schreibfehler sind nicht fatal.
 * Nicht thread-sicher; gedacht für den Render-Thread.
 */
public final class ShaderBinaryCache {

    private static final int MAGIC = 0x4B534243;
    private static final String SUFFIX = ".bin";
    private static final EngineLogger LOG = new EngineLogger();

    /**
     * Ein Programm-Binary.
     *
     * @param format Treiberformat
     * @param data   Nutzdaten
     */
    public record Binary(int format, byte[] data) {
    }

    /** Zugriff auf den Treiber. */
    public interface Backend {

        /**
         * Kennung aus Hersteller, Renderer und Treiberversion.
         *
         * @return Fingerprint
         */
        String driverFingerprint();

        /**
         * Meldet, ob der Treiber Programm-Binaries unterstützt.
         *
         * @return {@code true} bei mindestens einem Binärformat
         */
        boolean supportsBinaries();

        /**
         * Liest das Binary eines gelinkten Programms.
         *
         * @param program Programm
         * @return Binary oder {@code null}, wenn der Treiber keines liefert
         */
        Binary retrieve(int program);

        /**
         * Erzeugt ein Programm aus einem Binary.
         *
         * @param binary Binary
         * @return Programm oder {@code 0}, wenn der Treiber es ablehnt
         */
        int load(Binary binary);
    }

    private final Path root;
    private final Backend backend;
    private Path directory;
    private long compiled;
    private long loaded;

    /**
     * Erzeugt den Cache.
     *
     * @param root    Cache-Wurzelverzeichnis
     * @param backend Treiberzugriff
     */
    public ShaderBinaryCache(Path root, Backend backend) {
        this.root = Objects.requireNonNull(root, "root");
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    /**
     * Liefert ein gelinktes Programm: aus dem Cache oder über {@code compiler}.
     *
     * @param vertexSrc   Vertex-Quelle
     * @param fragmentSrc Fragment-Quelle
     * @param compiler    übersetzt und linkt (Programm sollte mit Retrievable-Hint gelinkt sein)
     * @return Programmname
     */
    public int program(String vertexSrc, String fragmentSrc, IntSupplier compiler) {
        if (!backend.supportsBinaries()) {
            compiled++;
            return compiler.getAsInt();
        }
        Path file = directory().resolve(sha256(vertexSrc.length() + ":" + vertexSrc + fragmentSrc) + SUFFIX);
        Binary cached = read(file);
        if (cached != null) {
            int program = backend.load(cached);
            if (program != 0) {
                loaded++;
                return program;
            }
        }
        int program = compiler.getAsInt();
        compiled++;
        Binary binary = backend.retrieve(program);
        if (binary != null) {
            write(file, binary);
        }
        return program;
    }

    /**
     * Zahl der übersetzten Programme.
     *
     * @return Anzahl
     */
    public long compiledCount() {
        return compiled;
    }

    /**
     * Zahl der aus dem Cache geladenen Programme.
     *
     * @return Anzahl
     */
    public long loadedCount() {
        return loaded;
    }

    private Path directory() {
        if (directory == null) {
            directory = root.resolve(sha256(backend.driverFingerprint()));
            discardOtherDrivers();
        }
        return directory;
    }

    private void discardOtherDrivers() {
        if (!Files.isDirectory(root)) {
            return;
        }
        try (DirectoryStream<Path> dirs = Files.newDirectoryStream(root, Files::isDirectory)) {
            for (Path dir : dirs) {
                if (dir.equals(directory) || !String.valueOf(dir.getFileName()).matches("[0-9a-f]{64}")) {
                    continue;
                }
                try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*" + SUFFIX)) {
                    for (Path f : files) {
                        Files.delete(f);
                    }
                }
                Files.delete(dir);
            }
        } catch (IOException e) {
            // Aufräumen ist optional: veraltete Verzeichnisse werden nie gelesen.
            LOG.warn("ShaderBinaryCache: Aufräumen fehlgeschlagen: " + e.getMessage());
        }
    }

    private static Binary read(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            ByteBuffer in = ByteBuffer.wrap(Files.readAllBytes(file));
            if (in.remaining() < 16 || in.getInt() != MAGIC) {
                return null;
            }
            int format = in.getInt();
            int crc = in.getInt();
            int length = in.getInt();
            if (length != in.remaining()) {
                return null;
            }
            byte[] data = new byte[length];
            in.get(data);
            return crc(data) == crc ? new Binary(format, data) : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static void write(Path file, Binary binary) {
        try {
            Files.createDirectories(file.getParent());
            ByteBuffer out = ByteBuffer.allocate(16 + binary.data().length);
            out.putInt(MAGIC).putInt(binary.format()).putInt(crc(binary.data())).putInt(binary.data().length)
                    .put(binary.data());
            Path tmp = Files.createTempFile(file.getParent(), "shader", ".tmp");
            Files.write(tmp, out.array());
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOG.warn("ShaderBinaryCache: Schreiben fehlgeschlagen: " + e.getMessage());
        }
    }

    private static int crc(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data);
        return (int) crc.getValue();
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return String.format(Locale.ROOT, "%064x", new BigInteger(1, digest));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** OpenGL-Zugriff über {@code glGetProgramBinary} (GL 4.1 bzw. {@code ARB_get_program_binary}). */
    public static final class GlBackend implements Backend {

        /** Erzeugt das Backend; ein aktueller GL-Kontext wird erst bei der Benutzung verlangt. */
        public GlBackend() {
        }

        @Override
        public String driverFingerprint() {
            return GL11.glGetString(GL11.GL_VENDOR) + '|' + GL11.glGetString(GL11.GL_RENDERER) + '|'
                    + GL11.glGetString(GL11.GL_VERSION) + '|'
                    + GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION);
        }

        @Override
        public boolean supportsBinaries() {
            return (GL.getCapabilities().OpenGL41 || GL.getCapabilities().GL_ARB_get_program_binary)
                    && GL11.glGetInteger(GL41.GL_NUM_PROGRAM_BINARY_FORMATS) > 0;
        }

        @Override
        public Binary retrieve(int program) {
            int length = GL20.glGetProgrami(program, GL41.GL_PROGRAM_BINARY_LENGTH);
            if (length <= 0) {
                return null;
            }
            ByteBuffer buffer = MemoryUtil.memAlloc(length);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer written = stack.mallocInt(1);
                IntBuffer format = stack.mallocInt(1);
                GL41.glGetProgramBinary(program, written, format, buffer);
                byte[] data = new byte[written.get(0)];
                buffer.get(data);
                return data.length == 0 ? null : new Binary(format.get(0), data);
            } finally {
                MemoryUtil.memFree(buffer);
            }
        }

        @Override
        public int load(Binary binary) {
            ByteBuffer buffer = MemoryUtil.memAlloc(binary.data().length);
            try {
                buffer.put(binary.data()).flip();
                int program = GL20.glCreateProgram();
                GL41.glProgramBinary(program, binary.format(), buffer);
                if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
                    GL20.glDeleteProgram(program);
                    GL11.glGetError();
                    return 0;
                }
                return program;
            } finally {
                MemoryUtil.memFree(buffer);
            }
        }
    }
}
