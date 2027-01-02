package de.swfdtf.graphics;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2748}: gespiegelte Textbox. */
class Chapter9MirroredNineSliceTest {

    @Test
    void theLeftOrnamentMovesToTheRightAndIsFlipped() {
        NineSliceDrawable box = new NineSliceDrawable(1, 100, 100, 40, 10, 10, 10);
        List<NineSliceDrawable.SliceQuad> plain = box.computeSlices(20, 0, 300, 100);

        List<NineSliceDrawable.SliceQuad> mirrored = NineSliceDrawable.mirror(plain, 20, 300);

        Rect2f left = plain.get(0).destRect();
        Rect2f moved = mirrored.get(0).destRect();
        assertEquals(20 + 300 - 40, moved.x(), 0.001f);
        assertEquals(left.width(), moved.width(), 0.001f);
        assertEquals(-plain.get(0).uvRect().width(), mirrored.get(0).uvRect().width(), 0.001f);
        assertEquals(plain.get(0).uvRect().x() + plain.get(0).uvRect().width(), mirrored.get(0).uvRect().x(), 0.001f);
    }
}
