package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.Deflater;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Ziel {@code #1483} mit selbst erzeugten Dateien nach der Formatspezifikation; eine Exportreferenz aus Aseprite
 * liegt nicht vor.
 */
class AsepriteAssetLoaderTest {

    private static final byte[] RED = {(byte) 255, 0, 0, (byte) 255};
    private static final byte[] BLUE = {0, 0, (byte) 255, (byte) 255};

    private static ByteBuffer buffer() {
        return ByteBuffer.allocate(4096).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static byte[] bytes(ByteBuffer b) {
        byte[] out = new byte[b.position()];
        b.flip().get(out);
        return out;
    }

    private static void string(ByteBuffer b, String s) {
        b.putShort((short) s.length()).put(s.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] chunk(int type, byte[] body) {
        ByteBuffer b = buffer();
        b.putInt(body.length + 6).putShort((short) type).put(body);
        return bytes(b);
    }

    private static byte[] layer(int blend) {
        ByteBuffer b = buffer();
        b.putShort((short) 1).putShort((short) 0).putShort((short) 0).putInt(0).putShort((short) blend)
                .put((byte) 255).put(new byte[3]);
        string(b, "l");
        return chunk(0x2004, bytes(b));
    }

    private static byte[] cel(int x, int type, byte[] payload) {
        ByteBuffer b = buffer();
        b.putShort((short) 0).putShort((short) x).putShort((short) 0).put((byte) 255).putShort((short) type)
                .putShort((short) 0).put(new byte[5]).put(payload);
        return chunk(0x2005, bytes(b));
    }

    private static byte[] image(int w, int h, byte[] pixels, boolean compressed) {
        ByteBuffer b = buffer();
        b.putShort((short) w).putShort((short) h);
        if (compressed) {
            Deflater d = new Deflater();
            d.setInput(pixels);
            d.finish();
            byte[] packed = new byte[256];
            b.put(packed, 0, d.deflate(packed));
            d.end();
        } else {
            b.put(pixels);
        }
        return bytes(b);
    }

    private static byte[] file(int depth, int width, List<byte[]>... frames) {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        int duration = 100;
        for (List<byte[]> chunks : frames) {
            int size = 16 + chunks.stream().mapToInt(c -> c.length).sum();
            ByteBuffer head = buffer();
            head.putInt(size).putShort((short) 0xF1FA).putShort((short) chunks.size()).putShort((short) duration)
                    .put(new byte[2]).putInt(0);
            body.writeBytes(bytes(head));
            chunks.forEach(body::writeBytes);
            duration += 50;
        }
        ByteBuffer h = buffer();
        h.putInt(128 + body.size()).putShort((short) 0xA5E0).putShort((short) frames.length)
                .putShort((short) width).putShort((short) 1).putShort((short) depth).putInt(1);
        h.position(128);
        h.put(body.toByteArray());
        return bytes(h);
    }

    private static byte[] tagsAndSlice() {
        ByteBuffer b = buffer();
        b.putShort((short) 1).put(new byte[8]).putShort((short) 0).putShort((short) 1).put((byte) 2)
                .putShort((short) 0).put(new byte[10]);
        string(b, "walk");
        return chunk(0x2018, bytes(b));
    }

    private static byte[] slice() {
        ByteBuffer b = buffer();
        b.putInt(1).putInt(2).putInt(0);
        string(b, "anchor");
        b.putInt(0).putInt(0).putInt(0).putInt(2).putInt(1).putInt(1).putInt(0);
        return chunk(0x2022, bytes(b));
    }

    @Test
    void readsCelsDurationsTagsAndSlicesLikeTheJsonExport() {
        byte[] pixels = {(byte) 255, 0, 0, (byte) 255, 0, 0, (byte) 255, (byte) 255};
        ByteBuffer link = buffer();
        link.putShort((short) 0);
        byte[] data = file(32, 2,
                List.of(layer(0), cel(0, 2, image(2, 1, pixels, true)), tagsAndSlice(), slice()),
                List.of(cel(1, 0, image(1, 1, BLUE, false))),
                List.of(cel(0, 1, bytes(link))));
        AsepriteAssetLoader.Sprite sprite = AsepriteAssetLoader.parse(data);
        assertArrayEquals(pixels, sprite.frames().get(0).rgba());
        assertArrayEquals(new byte[] {0, 0, 0, 0, 0, 0, (byte) 255, (byte) 255}, sprite.frames().get(1).rgba());
        assertArrayEquals(pixels, sprite.frames().get(2).rgba());
        assertEquals(List.of(100, 150, 200), sprite.frames().stream().map(AsepriteAssetLoader.Frame::durationMs)
                .toList());
        assertEquals("walk", sprite.tags().get(0).name());
        assertEquals(List.of(0, 1), sprite.tags().get(0).sequence());

        byte[] sheet = new byte[16];
        System.arraycopy(pixels, 0, sheet, 0, 8);
        System.arraycopy(BLUE, 0, sheet, 8, 4);
        String json = "{\"frames\":{\"a 0\":{\"frame\":{\"x\":0,\"y\":0,\"w\":2,\"h\":1},"
                + "\"spriteSourceSize\":{\"x\":0,\"y\":0},\"sourceSize\":{\"w\":2,\"h\":1},\"duration\":100},"
                + "\"a 1\":{\"frame\":{\"x\":2,\"y\":0,\"w\":1,\"h\":1},\"spriteSourceSize\":{\"x\":1,\"y\":0},"
                + "\"sourceSize\":{\"w\":2,\"h\":1},\"duration\":150}},"
                + "\"meta\":{\"frameTags\":[{\"name\":\"walk\",\"from\":0,\"to\":1,\"direction\":\"pingpong\"}],"
                + "\"slices\":[{\"name\":\"anchor\",\"keys\":[{\"frame\":0,\"bounds\":{\"x\":0,\"y\":0,\"w\":2,"
                + "\"h\":1},\"pivot\":{\"x\":1,\"y\":0}}]}]}}";
        AsepriteAssetLoader.Sprite export = AsepriteAssetLoader.parseJson(json, sheet, 4);
        for (int f = 0; f < 2; f++) {
            assertArrayEquals(export.frames().get(f).rgba(), sprite.frames().get(f).rgba());
            assertEquals(export.frames().get(f).durationMs(), sprite.frames().get(f).durationMs());
        }
        assertEquals(export.tags(), sprite.tags());
        assertEquals(export.slices(), sprite.slices());
    }

    @Test
    void readsIndexedPaletteAndRejectsUnsupportedContent() {
        ByteBuffer palette = buffer();
        palette.putInt(2).putInt(0).putInt(1).put(new byte[8]).putShort((short) 0).put(BLUE)
                .putShort((short) 0).put(RED);
        byte[] data = file(8, 2, List.of(chunk(0x2019, bytes(palette)), layer(0),
                cel(0, 0, image(2, 1, new byte[] {0, 1}, false))));
        assertArrayEquals(new byte[] {0, 0, 0, 0, (byte) 255, 0, 0, (byte) 255},
                AsepriteAssetLoader.parse(data).frames().get(0).rgba());
        byte[] multiply = file(32, 1, List.of(layer(1), cel(0, 0, image(1, 1, RED, false))));
        assertThrows(IllegalArgumentException.class, () -> AsepriteAssetLoader.parse(multiply));
        assertThrows(IllegalArgumentException.class, () -> AsepriteAssetLoader.parse(new byte[10]));
    }
}
