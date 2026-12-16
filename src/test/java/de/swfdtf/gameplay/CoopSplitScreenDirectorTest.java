package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Akzeptanz {@code #3037}: Viewports überlappen nie, Spieler 2 beeinflusst nie Spieler 1. */
class CoopSplitScreenDirectorTest {

    private static final CoopSplitScreenDirector.Player P1 = CoopSplitScreenDirector.Player.ONE;
    private static final CoopSplitScreenDirector.Player P2 = CoopSplitScreenDirector.Player.TWO;
    private static final CoopSplitScreenDirector.DeviceKind KEYS = CoopSplitScreenDirector.DeviceKind.KEYBOARD;
    private static final CoopSplitScreenDirector.DeviceKind PAD = CoopSplitScreenDirector.DeviceKind.GAMEPAD;

    @Test
    void viewportsNeverOverlapAndTileTheTarget() {
        CoopSplitScreenDirector director = new CoopSplitScreenDirector(2, 2);
        for (int width = 2; width <= 200; width++) {
            for (int height : new int[] {2, 3, 101, 720, 1081}) {
                director.resize(width, height);
                for (CoopSplitScreenDirector.Split split : CoopSplitScreenDirector.Split.values()) {
                    director.setSplit(split);
                    assertTiles(director, width, height);
                }
            }
        }
        Random random = new Random(1);
        director.resize(1921, 1081);
        for (int i = 0; i < 2000; i++) {
            director.follow(random.nextInt(500), random.nextInt(500), random.nextInt(500), random.nextInt(500));
            assertTiles(director, 1921, 1081);
        }
        director.follow(0, 0, 1000, 10);
        assertEquals(CoopSplitScreenDirector.Split.VERTICAL, director.split());
        director.follow(0, 0, 10, 1000);
        assertEquals(CoopSplitScreenDirector.Split.HORIZONTAL, director.split());
        assertNotSame(director.camera(P1), director.camera(P2));
        assertEquals(1000, director.camera(P2).y());
        assertEquals(0, director.camera(P1).y());
    }

    @Test
    void playerTwoInputNeverReachesPlayerOne() {
        CoopSplitScreenDirector director = new CoopSplitScreenDirector(1280, 720);
        CoopSplitScreenDirector.Profile wasd = profile(KEYS, 0, 65, 68);
        CoopSplitScreenDirector.Profile arrows = profile(KEYS, 0, 263, 262);
        director.assign(P1, wasd);
        assertThrows(IllegalStateException.class, () -> director.assign(P2, wasd));
        director.assign(P2, arrows);
        director.dispatch(KEYS, 0, 65, true);
        Set<CoopSplitScreenDirector.Action> before = director.actions(P1);
        Random random = new Random(3);
        for (int i = 0; i < 5000; i++) {
            int code = random.nextBoolean() ? 263 : 262;
            assertEquals(P2, director.dispatch(KEYS, 0, code, random.nextBoolean()));
            assertEquals(before, director.actions(P1));
        }
        assertNull(director.dispatch(KEYS, 1, 65, false), "fremde Tastatur");
        assertNull(director.dispatch(PAD, 0, 65, false), "fremde Geräteart");
        assertEquals(before, director.actions(P1));

        director.assign(P2, profile(PAD, 0, 14, 15));
        assertThrows(IllegalStateException.class, () -> director.assign(P1, profile(PAD, 0, 1, 2)));
        director.dispatch(PAD, 0, 14, true);
        assertEquals(before, director.actions(P1));
        director.dispatch(PAD, 0, 14, false);
        assertFalse(director.actions(P2).contains(CoopSplitScreenDirector.Action.LEFT));
    }

    private static CoopSplitScreenDirector.Profile profile(CoopSplitScreenDirector.DeviceKind kind, int device,
            int left, int right) {
        return new CoopSplitScreenDirector.Profile(kind, device,
                Map.of(left, CoopSplitScreenDirector.Action.LEFT, right, CoopSplitScreenDirector.Action.RIGHT));
    }

    private static void assertTiles(CoopSplitScreenDirector director, int width, int height) {
        CoopSplitScreenDirector.Viewport a = director.viewport(P1);
        CoopSplitScreenDirector.Viewport b = director.viewport(P2);
        assertFalse(a.overlaps(b), a + " / " + b);
        assertEquals((long) width * height, (long) a.width() * a.height() + (long) b.width() * b.height());
        for (CoopSplitScreenDirector.Viewport v : new CoopSplitScreenDirector.Viewport[] {a, b}) {
            assertFalse(v.x() < 0 || v.y() < 0 || v.x() + v.width() > width || v.y() + v.height() > height
                    || v.width() < 1 || v.height() < 1, v.toString());
        }
    }
}
