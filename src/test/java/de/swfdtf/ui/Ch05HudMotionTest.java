package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bewegungs-Ziele {@code #1865} bis {@code #1869}. */
class Ch05HudMotionTest {

    private static final double FRAME = 1.0 / 60.0;

    private static UiNode box(float x, float y, float w, float h) {
        UiNode node = new Fixed();
        node.layout(new Rect2f(x, y, w, h));
        return node;
    }

    @Test
    void heroStaysVisibleEveryFrameAndLandsOnTargetRect() {
        HeroTransitionCoordinator hero = new HeroTransitionCoordinator();
        UiNode from = box(10, 20, 100, 60);
        UiNode to = box(500, 300, 320, 200);
        hero.register(from, "thumb", 4, (p, t, r, radius) -> { });
        hero.register(to, "thumb", 16, (p, t, r, radius) -> { });
        assertEquals(1, hero.begin(from, to));
        assertEquals(from.getBounds(), hero.flightBounds("thumb"));
        assertEquals(0.0f, from.getAlpha());
        assertEquals(0.0f, to.getAlpha());
        float lastX = from.getBounds().x();
        int frames = 0;
        while (hero.isRunning() && frames++ < 600) {
            hero.update(FRAME);
            // Genau eine Darstellung je Frame: entweder die fliegende Kopie oder das Ziel.
            assertEquals(hero.isRunning(), to.getAlpha() == 0.0f);
            if (hero.isRunning()) {
                Rect2f now = hero.flightBounds("thumb");
                assertTrue(now.x() >= lastX - 0.01f);
                lastX = now.x();
            }
        }
        assertFalse(hero.isRunning());
        assertEquals(1.0f, to.getAlpha());
        assertEquals(1.0f, from.getAlpha());
        assertEquals(500.0f, lastX, 0.5f);
    }

    @Test
    void heroInterruptionStartsAtDisplayedRectAndReducedMotionSkipsFlight() {
        HeroTransitionCoordinator hero = new HeroTransitionCoordinator();
        UiNode a = box(0, 0, 50, 50);
        UiNode b = box(400, 0, 50, 50);
        hero.register(a, "i", 0, (p, t, r, radius) -> { });
        hero.register(b, "i", 0, (p, t, r, radius) -> { });
        hero.begin(a, b);
        for (int i = 0; i < 8; i++) {
            hero.update(FRAME);
        }
        Rect2f mid = hero.flightBounds("i");
        hero.begin(b, a);
        assertEquals(mid.x(), hero.flightBounds("i").x(), 0.01f);
        HeroTransitionCoordinator calm = new HeroTransitionCoordinator();
        calm.setReduceMotion(true);
        calm.register(a, "i", 0, (p, t, r, radius) -> { });
        calm.register(b, "i", 0, (p, t, r, radius) -> { });
        assertEquals(0, calm.begin(a, b));
    }

    @Test
    void filteringFiveOfTwelveCardsGlidesSurvivorsToNewSlots() {
        GridBox grid = new GridBox(4);
        List<UiNode> cards = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            UiNode card = new Fixed().setPreferredSize(100, 100);
            cards.add(card);
            grid.addChild(card);
        }
        FlipLayoutAnimator flip = new FlipLayoutAnimator(grid);
        flip.layout(new Rect2f(0, 0, 440, 340));
        Map<UiNode, Rect2f> before = new java.util.IdentityHashMap<>();
        cards.forEach(c -> before.put(c, c.getBounds()));
        flip.reflow(() -> {
            for (int i : new int[] {0, 2, 3, 5, 8}) {
                grid.removeChild(cards.get(i));
            }
        });
        assertEquals(7, grid.getChildren().size());
        for (UiNode card : grid.getChildren()) {
            assertEquals(before.get(card), flip.displayedBounds(card));
        }
        UiNode moved = cards.get(11);
        assertFalse(before.get(moved).equals(moved.getBounds()));
        Rect2f previous = flip.displayedBounds(moved);
        double travel = Math.hypot(moved.getBounds().x() - previous.x(), moved.getBounds().y() - previous.y());
        for (int frame = 0; frame < 300 && flip.isAnimating(); frame++) {
            flip.update(FRAME);
            Rect2f now = flip.displayedBounds(moved);
            assertTrue(Math.hypot(now.x() - previous.x(), now.y() - previous.y()) < travel * 0.2);
            previous = now;
        }
        assertFalse(flip.isAnimating());
        for (UiNode card : grid.getChildren()) {
            assertEquals(card.getBounds(), flip.displayedBounds(card));
        }
        flip.setReduceMotion(true);
        flip.reflow(() -> grid.removeChild(cards.get(1)));
        assertFalse(flip.isAnimating());
    }

    @Test
    void fiftyStaggeredEntriesAreReadyWithin280Millis() {
        VBox list = new VBox();
        for (int i = 0; i < 50; i++) {
            list.addChild(new Fixed());
        }
        StaggeredChoreography choreography = new StaggeredChoreography(list,
                StaggeredChoreography.Timing.parse(Map.of("stagger", "35ms")));
        choreography.enter();
        assertEquals(0.0f, list.getChildren().get(49).getAlpha());
        assertTrue(choreography.totalMillis(50) <= 280.0);
        assertTrue(choreography.delayMillis(49, 50) + 150.0 <= 280.0 + 1.0e-9);
        for (int ms = 0; ms < 280; ms++) {
            choreography.update(0.001);
        }
        for (UiNode child : list.getChildren()) {
            assertEquals(1.0f, child.getAlpha(), 1.0e-4f);
        }
        assertEquals(35.0, choreography.delayMillis(1, 3), 1.0e-9);
        choreography.exit();
        choreography.update(0.3);
        assertEquals(0.0f, list.getChildren().get(49).getAlpha(), 1.0e-4f);
        choreography.setReduceMotion(true);
        assertEquals(0.0, choreography.delayMillis(49, 50));
    }

    private static AnimationTrack fade(AnimationTrack.LoopMode loop) {
        return new AnimationTrack(2.0, loop, "cubic-bezier(0.4, 0, 0.2, 1)")
                .key(0.0, "opacity", "0").key(1.0, "opacity", "1")
                .key(0.0, "color", "#000000").key(1.0, "color", "#ff8000")
                .key(0.0, "translate", "0 0").key(1.0, "translate", "10 20");
    }

    @Test
    void keyframePlayerPauseReverseSpeedAreDeterministicInGameAndRealTime() {
        AnimationTrack.Player coarse = new AnimationTrack.Player(fade(AnimationTrack.LoopMode.LOOP),
                AnimationTrack.Clock.GAME);
        AnimationTrack.Player fine = new AnimationTrack.Player(fade(AnimationTrack.LoopMode.LOOP),
                AnimationTrack.Clock.GAME);
        coarse.advance(0.5);
        for (int i = 0; i < 500; i++) {
            fine.advance(0.001);
        }
        assertEquals(coarse.progress(), fine.progress());
        assertEquals(0.25, fine.progress());
        fine.setPaused(true);
        fine.advance(10.0);
        assertEquals(0.25, fine.progress());
        fine.setPaused(false);
        fine.setReversed(true);
        fine.setSpeed(2.0);
        fine.advance(0.5);
        assertEquals(0.75, fine.progress());

        AtomicLong now = new AtomicLong();
        AnimationTrack.Player real = new AnimationTrack.Player(fade(AnimationTrack.LoopMode.PINGPONG),
                AnimationTrack.Clock.REAL, now::get);
        now.addAndGet(3_000_000_000L);
        real.advance(999.0);
        assertEquals(0.5, real.progress());
        assertEquals(10.0 * real.value(AnimationTrack.Property.OPACITY, -1),
                real.value(AnimationTrack.Property.TRANSLATE_X, -1), 1.0e-6);
        real.setPaused(true);
        now.addAndGet(5_000_000_000L);
        real.advance(0);
        assertEquals(0.5, real.progress());
        real.setPaused(false);
        real.setReversed(true);
        real.setSpeed(0.5);
        now.addAndGet(1_000_000_000L);
        real.advance(0);
        assertEquals(0.75, real.progress());
        real.seek(1.0);
        assertEquals(0xff8000, (int) real.value(AnimationTrack.Property.COLOR, 0));
    }

    @Test
    void vjavaKeyframesBlockDrivesScreenNodeAndStaggerPropertyWorks() {
        String script = String.join("\n",
                "screen pulse:",
                "    keyframes \"blink\" duration=1.0 loop=\"pingpong\":",
                "        0%:",
                "            opacity 0.2",
                "            color \"#ff0000\"",
                "        100%:",
                "            opacity 1.0",
                "            color \"#0000ff\"",
                "    vbox stagger=\"35ms\":",
                "        text \"a\"",
                "        text \"b\"",
                "");
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("pulse.vjava"), script);
        Screen screen = ScreenAstBuilder.build(ast.screens().get(0), null, ignored -> { });
        screen.setVisible(true);
        screen.update(0.5);
        AnimationTrack.Player player = screen.getKeyframePlayer("blink");
        assertNotNull(player);
        assertEquals(0.6f, screen.getRoot().getAlpha(), 1.0e-5f);
        screen.update(1.0);
        assertEquals(0.5, player.progress(), 1.0e-9);
        UiNode vbox = screen.getRoot().getChildren().get(0);
        assertEquals(1.0f, vbox.getChildren().get(1).getAlpha(), 1.0e-4f);
    }

    @Test
    void regrabbingClosingDrawerContinuesWithoutJumpAndKeepsVelocity() {
        InterruptibleGestureTracker drawer = new InterruptibleGestureTracker(300, 0, 0, 300);
        drawer.press(0, 0.0);
        for (int i = 1; i <= 5; i++) {
            drawer.drag(i * 20, i * 0.016);
        }
        assertEquals(100.0, drawer.value(), 1.0e-9);
        assertEquals(300.0, drawer.release(5 * 0.016));
        assertEquals(1250.0, drawer.velocity(), 1.0);
        drawer.update(FRAME);
        assertTrue(drawer.value() > 100.0 + 1250.0 * FRAME * 0.7);
        for (int i = 0; i < 3; i++) {
            drawer.update(FRAME);
        }
        double shown = drawer.value();
        drawer.press(40, 1.0);
        drawer.update(FRAME);
        assertEquals(shown, drawer.value(), 1.0e-9);
        drawer.drag(30, 1.02);
        assertTrue(Math.abs(drawer.value() - (shown - 10)) < 6.0);
        drawer.release(2.0);
        for (int i = 0; i < 300; i++) {
            drawer.update(FRAME);
        }
        assertTrue(drawer.value() == 0.0 || drawer.value() == 300.0);
        drawer.press(0, 3.0);
        drawer.drag(-500, 3.1);
        double rubber = drawer.value();
        drawer.press(-500, 3.2);
        drawer.drag(-500, 3.3);
        assertEquals(rubber, drawer.value(), 1.0e-6);
        drawer.release(4.0);
        drawer.setReduceMotion(true);
        drawer.animateTo(300);
        assertEquals(300.0, drawer.value());
    }
}
