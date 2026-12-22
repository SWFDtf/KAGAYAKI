package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Cache-Logik von {@link ShaderBinaryCache} gegen ein simuliertes Treiber-Backend ({@code #5561}). */
class ShaderBinaryCacheTest {

    private static final class FakeDriver implements ShaderBinaryCache.Backend {
        private final String version;
        private boolean reject;

        FakeDriver(String version) {
            this.version = version;
        }

        @Override
        public String driverFingerprint() {
            return "Vendor|GPU|" + version;
        }

        @Override
        public boolean supportsBinaries() {
            return true;
        }

        @Override
        public ShaderBinaryCache.Binary retrieve(int program) {
            return new ShaderBinaryCache.Binary(7, (version + program).getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public int load(ShaderBinaryCache.Binary binary) {
            return reject ? 0 : 99;
        }
    }

    @TempDir
    Path dir;

    private ShaderBinaryCache start(FakeDriver driver) {
        ShaderBinaryCache cache = new ShaderBinaryCache(dir, driver);
        cache.program("v1", "f1", () -> 1);
        cache.program("v2", "f2", () -> 2);
        return cache;
    }

    private List<Path> binaries() throws IOException {
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(p -> p.toString().endsWith(".bin")).sorted().toList();
        }
    }

    @Test
    void secondStartLoadsAndDriverChangeInvalidates() throws IOException {
        assertEquals(2, start(new FakeDriver("1.0")).compiledCount());
        ShaderBinaryCache second = start(new FakeDriver("1.0"));
        assertEquals(0, second.compiledCount());
        assertEquals(2, second.loadedCount());
        List<Path> old = binaries();

        ShaderBinaryCache updated = start(new FakeDriver("2.0"));
        assertEquals(2, updated.compiledCount());
        assertEquals(0, updated.loadedCount());
        assertEquals(2, binaries().size());
        old.forEach(p -> assertEquals(false, Files.exists(p), "alter Treiber verworfen: " + p));
    }

    @Test
    void corruptOrRejectedBinaryIsRecompiled() throws IOException {
        start(new FakeDriver("1.0"));
        Path first = binaries().get(0);
        byte[] data = Files.readAllBytes(first);
        data[data.length - 1] ^= 1;
        Files.write(first, data);
        assertEquals(1, start(new FakeDriver("1.0")).compiledCount());

        FakeDriver rejecting = new FakeDriver("1.0");
        rejecting.reject = true;
        assertEquals(2, start(rejecting).compiledCount());
    }
}
