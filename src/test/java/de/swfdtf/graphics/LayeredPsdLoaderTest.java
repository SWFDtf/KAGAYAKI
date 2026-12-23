package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayeredPsdLoaderTest {

    /** Baut eine minimale PSD mit zwei Ebenen: unten 2x2 unkomprimiert, oben 1x1 mit RLE im Rotkanal. */
    private static byte[] buildPsd() {
        ByteArrayOutputStream records = new ByteArrayOutputStream();
        ByteArrayOutputStream data = new ByteArrayOutputStream();

        // Ebene 0 "bottom": 2x2, Kanäle R,G,B,A unkomprimiert.
        int[][] bottomPlanes = {
            {10, 20, 30, 40}, {50, 60, 70, 80}, {90, 100, 110, 120}, {255, 255, 255, 255}};
        int[] bottomIds = {0, 1, 2, -1};
        writeRecord(records, 0, 0, 2, 2, bottomIds,
                new int[] {2 + 4, 2 + 4, 2 + 4, 2 + 4}, "norm", 255, "bottom");
        for (int[] plane : bottomPlanes) {
            writeRaw(data, plane);
        }

        // Ebene 1 "top": 1x1 bei (1,1), R per PackBits (Literal 200), G/B/A unkomprimiert.
        int[] topIds = {0, 1, 2, -1};
        writeRecord(records, 1, 1, 2, 2, topIds, new int[] {6, 2 + 1, 2 + 1, 2 + 1}, "mul ", 128, "top");
        data.write(0);
        data.write(1);
        data.write(0);
        data.write(2);
        data.write(0);
        data.write(200);
        writeRaw(data, new int[] {0});
        writeRaw(data, new int[] {0});
        writeRaw(data, new int[] {255});

        byte[] recordBytes = records.toByteArray();
        byte[] dataBytes = data.toByteArray();
        ByteArrayOutputStream info = new ByteArrayOutputStream();
        writeShort(info, 2);
        info.writeBytes(recordBytes);
        info.writeBytes(dataBytes);
        byte[] infoBytes = info.toByteArray();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(new byte[] {'8', 'B', 'P', 'S'});
        writeShort(out, 1);
        out.writeBytes(new byte[6]);
        writeShort(out, 4);
        writeInt(out, 2);
        writeInt(out, 2);
        writeShort(out, 8);
        writeShort(out, 3);
        writeInt(out, 0);
        writeInt(out, 0);
        writeInt(out, 4 + infoBytes.length + 4);
        writeInt(out, infoBytes.length);
        out.writeBytes(infoBytes);
        writeInt(out, 0);
        return out.toByteArray();
    }

    private static void writeRecord(ByteArrayOutputStream out, int left, int top, int right, int bottom,
            int[] ids, int[] lengths, String blend, int opacity, String name) {
        writeInt(out, top);
        writeInt(out, left);
        writeInt(out, bottom);
        writeInt(out, right);
        writeShort(out, ids.length);
        for (int c = 0; c < ids.length; c++) {
            writeShort(out, ids[c]);
            writeInt(out, lengths[c]);
        }
        out.writeBytes("8BIM".getBytes(StandardCharsets.US_ASCII));
        out.writeBytes(blend.getBytes(StandardCharsets.US_ASCII));
        out.write(opacity);
        out.write(0);
        out.write(0);
        out.write(0);
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        int paddedName = ((1 + nameBytes.length + 3) / 4) * 4;
        writeInt(out, 4 + 4 + paddedName);
        writeInt(out, 0);
        writeInt(out, 0);
        out.write(nameBytes.length);
        out.writeBytes(nameBytes);
        out.writeBytes(new byte[paddedName - 1 - nameBytes.length]);
    }

    private static void writeRaw(ByteArrayOutputStream out, int[] plane) {
        writeShort(out, 0);
        for (int v : plane) {
            out.write(v);
        }
    }

    private static void writeShort(ByteArrayOutputStream out, int value) {
        out.write((value >>> 8) & 0xFF);
        out.write(value & 0xFF);
    }

    private static void writeInt(ByteArrayOutputStream out, int value) {
        out.write((value >>> 24) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write(value & 0xFF);
    }

    @Test
    void layersKeepOrderOffsetsOpacityBlendAndPixels() {
        LayeredPsdLoader.Document doc = LayeredPsdLoader.load(buildPsd());
        assertEquals(2, doc.width());
        assertEquals(2, doc.height());
        assertEquals(2, doc.layers().size());

        LayeredPsdLoader.Layer bottom = doc.layers().get(0);
        assertEquals("bottom", bottom.name());
        assertEquals(0, bottom.left());
        assertEquals(0, bottom.top());
        assertEquals(2, bottom.width());
        assertEquals(255, bottom.opacity());
        assertEquals("norm", bottom.blendKey());
        assertTrue(bottom.visible());
        assertEquals(0xFF000000 | (10 << 16) | (50 << 8) | 90, bottom.argb()[0]);
        assertEquals(0xFF000000 | (40 << 16) | (80 << 8) | 120, bottom.argb()[3]);

        LayeredPsdLoader.Layer top = doc.layers().get(1);
        assertEquals("top", top.name());
        assertEquals(1, top.left());
        assertEquals(1, top.top());
        assertEquals(1, top.width());
        assertEquals(1, top.height());
        assertEquals(128, top.opacity());
        assertEquals("mul ", top.blendKey());
        assertArrayEquals(new int[] {0xFF000000 | (200 << 16)}, top.argb());
    }

    @Test
    void notAPsdFileIsRejected() {
        byte[] garbage = ByteBuffer.allocate(40).putInt(0x12345678).array();
        assertThrows(IllegalArgumentException.class, () -> LayeredPsdLoader.load(garbage));
    }

    @Test
    void truncatedFileIsRejectedInsteadOfReadingPastEnd() {
        byte[] full = buildPsd();
        byte[] cut = java.util.Arrays.copyOf(full, full.length - 40);
        assertThrows(IllegalArgumentException.class, () -> LayeredPsdLoader.load(cut));
        assertFalse(LayeredPsdLoader.load(full).layers().isEmpty());
    }
}
