package de.swfdtf.parser;

import de.swfdtf.graphics.Mesh3D;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Ersatzwege ohne {@code \p{L}} und {@code \R}, die die Web-Laufzeit nicht kennt. */
class Stage3DWebPortabilityTest {

    @Test
    void objectNamesKeepLettersAndDigits() {
        for (String good : new String[] {"tür_1", "_a", "Kiste2", "東"}) {
            assertDoesNotThrow(() -> VJavaParser.parse(Path.of("a.vjava"), "object3d " + good + ":\n    scale 1\n"),
                    good);
        }
        for (String bad : new String[] {"1a", "a-b", "a b"}) {
            assertThrows(VJavaParseException.class,
                    () -> VJavaParser.parse(Path.of("a.vjava"), "object3d " + bad + ":\n    scale 1\n"), bad);
        }
    }

    @Test
    void objLinesEndWithAnyNewline() {
        Mesh3D unix = Mesh3D.parseObj("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3\n", null, "a.obj");
        Mesh3D mixed = Mesh3D.parseObj("v 0 0 0\r\nv 1 0 0\rv 0 1 0\r\nf 1 2 3\r\n", null, "a.obj");

        assertArrayEquals(unix.getPositions(), mixed.getPositions());
        assertArrayEquals(unix.getIndices(), mixed.getIndices());
    }
}
