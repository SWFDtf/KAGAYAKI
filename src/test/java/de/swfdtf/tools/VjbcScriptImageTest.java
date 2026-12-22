package de.swfdtf.tools;

import de.swfdtf.core.PortableBinaryWriter;
import de.swfdtf.core.SaveCorruptionException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests zu {@code #5549}: versioniertes, endianness-neutrales {@code .vjbc}-Abbild ohne Compiler beim Laden.
 */
class VjbcScriptImageTest {

    private static final String SOURCE = """
            module calc
            def add(a: Int, b: Int) -> Int = a + b
            def pick(flag: Bool, x: Float) -> Float = if flag then x * 2.0 else x
            """;

    @Test
    void loadedImageRunsLikeTheDirectInterpreter() {
        byte[] image = VjbcScriptImage.compile("calc.vjava", SOURCE);
        KagayakiIr.Module loaded = VjbcScriptImage.load(image);
        assertEquals(5L, IrInterpreter.evaluate(loaded, "add", 2L, 3L));
        assertEquals(7.0, IrInterpreter.evaluate(loaded, "pick", true, 3.5));
        assertEquals(3.5, IrInterpreter.evaluate(loaded, "pick", false, 3.5));
        Object direct = AotSafeScriptVm.fromSource("calc.vjava", SOURCE).call("add", 4L, 9L);
        assertEquals(direct, IrInterpreter.evaluate(loaded, "add", 4L, 9L));
    }

    @Test
    void compilingTheSameSourceTwiceGivesIdenticalBytes() {
        byte[] first = VjbcScriptImage.compile("calc.vjava", SOURCE);
        byte[] second = VjbcScriptImage.compile("calc.vjava", SOURCE);
        assertArrayEquals(first, second);
    }

    @Test
    void headerIsLittleEndianAndVersioned() {
        byte[] image = VjbcScriptImage.compile("calc.vjava", SOURCE);
        assertEquals("KPB1", new String(image, 0, 4, StandardCharsets.US_ASCII));
        assertEquals(1, image[4] & 0xFF, "Containerformat-Version, Little-Endian u16");
        assertEquals(0, image[5] & 0xFF);
        assertEquals(VjbcScriptImage.SCHEMA_VERSION, image[6] & 0xFF, "Schemaversion, Little-Endian u16");
        assertEquals(VjbcScriptImage.SCHEMA_TAG.length(), image[8] & 0xFF, "Länge des Schema-Tags");
    }

    @Test
    void corruptedImageIsRejectedByChecksum() {
        byte[] image = VjbcScriptImage.compile("calc.vjava", SOURCE);
        byte[] damaged = Arrays.copyOf(image, image.length);
        damaged[image.length / 2] ^= 0x5A;
        assertThrows(SaveCorruptionException.class, () -> VjbcScriptImage.load(damaged));
    }

    @Test
    void foreignSchemaIsRejected() {
        byte[] save = new PortableBinaryWriter("save", 1).writeString("x").toByteArray();
        assertThrows(IllegalArgumentException.class, () -> VjbcScriptImage.load(save));
    }
}
