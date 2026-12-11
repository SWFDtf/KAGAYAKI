package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1836}: Maske, Karte, Zoom und Marker ohne GPU. */
class MinimapWidgetTest {

    @Test
    void revealIsIncrementalAndReportsOnlyTheChangedRegion() {
        FogOfWarMask mask = new FogOfWarMask(512, 512);
        assertNull(mask.consumeDirtyRegion());
        assertTrue(mask.reveal(100, 200, 20, 5));
        assertArrayEquals(new int[]{80, 180, 40, 40}, mask.consumeDirtyRegion());
        assertEquals(0, mask.fogAt(100, 200));
        assertEquals(255, mask.fogAt(121, 200));
        assertTrue(mask.fogAt(118, 200) > 0 && mask.fogAt(118, 200) < 255, "weicher Rand");
        assertTrue(!mask.reveal(100, 200, 20, 5), "nichts Neues");
        assertNull(mask.consumeDirtyRegion());
        assertTrue(mask.reveal(0, 511, 10, 0), "am Rand geklemmt");
    }

    @Test
    void zoomMarkersAndMapFollowTheWorld() {
        MinimapWidget map = new MinimapWidget(512, 512);
        map.layout(new Rect2f(100, 100, 200, 200));
        map.setTileMap(2, 1, new int[]{0, 1}, new String[]{"#ff0000", "#00ff00"});
        map.addVectorLine(0, 10, 511, 10, 3, "#0000ff");
        byte[] rgba = map.bakeMap();
        assertEquals((byte) 255, rgba[(300 * 512 + 10) * 4]);
        assertEquals((byte) 255, rgba[(300 * 512 + 500) * 4 + 1]);
        assertEquals((byte) 255, rgba[(10 * 512 + 40) * 4 + 2]);

        map.setPlayer(256, 256, 90, 30);
        assertEquals(new Rect2f(0, 0, 512, 512), map.viewRect());
        map.putMarker(new MinimapWidget.QuestMarker("q", 384, 128, "#ffcc00"));
        assertArrayEquals(new float[]{250, 150}, map.markerScreenPosition("q"), 0.01f);
        assertTrue(map.dispatchMouseScroll(150, 150, 1.0));
        assertEquals(1.15f, map.zoom(), 1e-4f);
        map.dispatchMouseScroll(150, 150, 0.5);
        assertTrue(map.zoom() > 1.15f && map.zoom() < 1.33f, "stufenlos");
        map.setZoom(4);
        assertEquals(new Rect2f(192, 192, 128, 128), map.viewRect());
        assertArrayEquals(new float[]{296, 104}, map.markerScreenPosition("q"), 0.01f);
        map.setPlayer(5, 5, 0, 30);
        assertEquals(new Rect2f(0, 0, 128, 128), map.viewRect());
        map.setZoom(99);
        assertEquals(MinimapWidget.MAX_ZOOM, map.zoom());
        map.removeMarker("q");
        assertNull(map.markerScreenPosition("q"));
    }
}
