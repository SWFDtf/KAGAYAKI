package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests für den typsicheren State-Speicher ({@code #1106}).
 */
class TypedStateStoreTest {

    /**
     * Beispiel-Struct mit eigenem Codec.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     */
    record Pos(int x, int y) {
    }

    /** Beispiel-Enum, das über seinen Namen kodiert wird. */
    enum Mood {
        CALM,
        ANGRY
    }

    private static final StateKey<Integer> HP = new StateKey<>("hp", Integer.class);
    private static final StateKey<Pos> POS = new StateKey<>("pos", Pos.class);
    private static final StateKey<Mood> MOOD = new StateKey<>("mood", Mood.class);

    private static StateCodecRegistry registry() {
        StateCodecRegistry codecs = new StateCodecRegistry();
        codecs.register(Pos.class, new StateCodec<>() {
            @Override
            public byte[] encode(Pos value) {
                return (value.x() + "," + value.y()).getBytes(StandardCharsets.UTF_8);
            }

            @Override
            public Pos decode(byte[] data) {
                String[] parts = new String(data, StandardCharsets.UTF_8).split(",");
                return new Pos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            }
        });
        codecs.registerEnum(Mood.class);
        return codecs;
    }

    @Test
    void storesReadsAndRestoresStructsAndEnumsThroughTypedHandles() {
        TypedStateStore store = new TypedStateStore(registry());
        store.put(HP, 87);
        store.put(POS, new Pos(3, -4));
        store.put(MOOD, Mood.ANGRY);

        assertEquals(Integer.valueOf(87), store.get(HP));
        assertEquals(new Pos(3, -4), store.get(POS));

        byte[] encodedPos = store.encode(POS);
        TypedStateStore restored = new TypedStateStore(registry());
        restored.restore(POS, encodedPos);
        restored.restore(MOOD, store.encode(MOOD));
        assertEquals(new Pos(3, -4), restored.get(POS));
        assertEquals(Mood.ANGRY, restored.get(MOOD));
        assertArrayEquals(encodedPos, restored.encode(POS));
    }

    @Test
    void wrongTypeTokenIsRejectedAtCompileTime(@TempDir Path dir) throws IOException {
        String ok = "import de.swfdtf.state.*;\n"
                + "class Probe { void f(TypedStateStore s, StateKey<Integer> k) { Integer v = s.get(k); } }";
        String bad = "import de.swfdtf.state.*;\n"
                + "class Probe { void f(TypedStateStore s, StateKey<Integer> k) { String v = s.get(k); } }";
        assertTrue(compiles(dir.resolve("ok"), ok));
        assertFalse(compiles(dir.resolve("bad"), bad));
    }

    @Test
    void readingWithMismatchedKeyTypeFailsAtRuntime() {
        TypedStateStore store = new TypedStateStore(registry());
        store.put(HP, 5);
        StateKey<String> asText = new StateKey<>("hp", String.class);
        assertThrows(ClassCastException.class, () -> store.find(asText));
        assertThrows(IllegalStateException.class, () -> store.put(asText, "x"));
    }

    @Test
    void missingValueAndUnregisteredCodecAreReported() {
        TypedStateStore store = new TypedStateStore(new StateCodecRegistry());
        assertThrows(NoSuchElementException.class, () -> store.get(HP));
        store.put(POS, new Pos(1, 1));
        assertThrows(IllegalStateException.class, () -> store.encode(POS));
    }

    private static boolean compiles(Path dir, String source) throws IOException {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        assumeTrue(javac != null, "Kein JDK-Compiler verfügbar");
        Files.createDirectories(dir);
        Path file = dir.resolve("Probe.java");
        Files.writeString(file, source, StandardCharsets.UTF_8);
        String classpath;
        try {
            classpath = Path.of(TypedStateStore.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                    .toString();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        int rc = javac.run(null, null, null, "-classpath", classpath, "-d", dir.toString(), file.toString());
        return rc == 0;
    }
}
