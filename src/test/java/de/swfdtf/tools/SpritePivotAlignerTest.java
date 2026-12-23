package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Belegt {@code #1384}: nach dem Ausgleich bleibt die Bodenlinie aller Varianten bei 0 Pixeln Abweichung. */
@Timeout(60)
class SpritePivotAlignerTest {

    private static final int W = 16;
    private static final int H = 48;

    /** Erzeugt eine Variante, deren sichtbarer Körper von {@code top} bis {@code bottom} reicht. */
    private static PngImageCodec.Image variant(int top, int bottom, int alpha) {
        byte[] rgba = new byte[W * H * 4];
        for (int y = top; y <= bottom; y++) {
            for (int x = 4; x < 12; x++) {
                int idx = (y * W + x) * 4;
                rgba[idx] = (byte) 200;
                rgba[idx + 3] = (byte) alpha;
            }
        }
        return new PngImageCodec.Image(W, H, rgba);
    }

    @Test
    void groundLineIsIdenticalForAllExpressionVariantsAfterOffsets() {
        List<PngImageCodec.Image> variants = new ArrayList<>();
        int[] bottoms = {30, 31, 29, 33, 30, 28, 32, 31, 30, 29};
        for (int i = 0; i < bottoms.length; i++) {
            variants.add(variant(bottoms[i] - 20, bottoms[i], 255));
        }
        int[] offsets = SpritePivotAligner.groundOffsets(variants, 0);

        int reference = bottoms[3];
        for (int i = 0; i < variants.size(); i++) {
            int aligned = SpritePivotAligner.alphaBounds(variants.get(i), 0).bottom() + offsets[i];
            assertEquals(reference, aligned, "Variante " + i + " weicht von der Bodenlinie ab");
        }
    }

    @Test
    void faintTailBelowThresholdDoesNotMoveGroundLine() {
        PngImageCodec.Image body = variant(10, 30, 255);
        byte[] rgba = body.rgba();
        for (int y = 31; y <= 40; y++) {
            for (int x = 4; x < 12; x++) {
                rgba[(y * W + x) * 4 + 3] = (byte) 5;
            }
        }
        PngImageCodec.Image withTail = new PngImageCodec.Image(W, H, rgba);
        assertEquals(30, SpritePivotAligner.alphaBounds(withTail, 10).bottom());
        assertArrayEquals(new int[] {0, 0}, SpritePivotAligner.groundOffsets(List.of(body, withTail), 10));
    }

    @Test
    void emptyVariantIsRejected() {
        PngImageCodec.Image empty = variant(0, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> SpritePivotAligner.alphaBounds(empty, 0));
    }
}
