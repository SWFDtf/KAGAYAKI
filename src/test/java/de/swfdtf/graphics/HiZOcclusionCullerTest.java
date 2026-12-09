package de.swfdtf.graphics;

import de.swfdtf.graphics.HiZOcclusionCuller.FrameStats;
import de.swfdtf.graphics.HiZOcclusionCuller.Occludee;
import de.swfdtf.graphics.HiZOcclusionCuller.SoftwareRenderer;
import de.swfdtf.graphics.HiZPyramid.Convention;
import de.swfdtf.graphics.ReversedZDepth.DepthMode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1629}: Eine verdeckte Innenraum-Szene hinter einer Wand reduziert die effektiven Draw-Calls um
 * mindestens 70 % bei 0 sichtbaren Fehlaussortierungen (Pixel-für-Pixel-Vergleich der Objekt-ID-Bilder gegen das
 * Zeichnen aller Objekte).
 */
class HiZOcclusionCullerTest {

    private static final int W = 192;
    private static final int H = 108;
    private static final int FRAMES = 36;

    private static float[] viewProj(Convention convention, float camX, float camY, float camZ, float yawDegrees) {
        double aspect = (double) W / H;
        float[] proj = convention == Convention.REVERSED_Z
                ? ReversedZDepth.finiteProjection(60.0, aspect, 0.5, 200.0)
                : ReversedZDepth.conventionalProjection(60.0, aspect, 0.5, 200.0);
        double yaw = Math.toRadians(yawDegrees);
        float c = (float) Math.cos(yaw);
        float s = (float) Math.sin(yaw);
        // View = R_y(-yaw) * T(-cam), spaltenweise
        float[] rot = {c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1};
        float[] trans = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, -camX, -camY, -camZ, 1};
        return ReversedZDepth.multiply(proj, ReversedZDepth.multiply(rot, trans));
    }

    /**
     * Innenraum: eine Wand, dahinter ein Raster aus 192 Objekten, davor 12 sichtbare Objekte; bei schmaler Wand
     * zusätzlich 10 seitlich sichtbare.
     *
     * @param wallHalfWidth halbe Wandbreite ({@code 14}: verdeckt den ganzen Innenraum; {@code 8}: Ränder frei)
     */
    private static List<Occludee> scene(float wallHalfWidth) {
        List<Occludee> list = new ArrayList<>();
        int id = 1;
        list.add(new Occludee(id++, new float[]{-wallHalfWidth, -12f, -12.3f},
                new float[]{wallHalfWidth, 12f, -11f}));
        Random random = new Random(1629L);
        for (int iz = 0; iz < 2; iz++) {
            for (int iy = 0; iy < 8; iy++) {
                for (int ix = 0; ix < 12; ix++) {
                    float x = -19.25f + ix * 3.5f + random.nextFloat() * 0.3f;
                    float y = -10f + iy * 2.9f + random.nextFloat() * 0.3f;
                    float z = (iz == 0 ? -25f : -35f) + random.nextFloat() * 0.4f;
                    float r = 0.6f + random.nextFloat() * 0.5f;
                    list.add(new Occludee(id++, new float[]{x - r, y - r, z - r}, new float[]{x + r, y + r, z + r}));
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            float x = -6f + i * 1.1f;
            float y = -3f + (i % 4) * 1.9f;
            float z = -3f - i * 0.43f;
            list.add(new Occludee(id++, new float[]{x - 0.45f, y - 0.45f, z - 0.45f},
                    new float[]{x + 0.45f, y + 0.45f, z + 0.45f}));
        }
        for (int i = 0; i < (wallHalfWidth < 10f ? 10 : 0); i++) {
            float x = (i % 2 == 0 ? 1 : -1) * (25f + i * 0.9f);
            float y = -8f + i * 1.7f;
            float z = -30f - i * 0.37f;
            list.add(new Occludee(id++, new float[]{x - 0.8f, y - 0.8f, z - 0.8f},
                    new float[]{x + 0.8f, y + 0.8f, z + 0.8f}));
        }
        return list;
    }

    private static DepthMode mode(Convention c) {
        return c == Convention.REVERSED_Z ? DepthMode.REVERSED_FLOAT32 : DepthMode.CONVENTIONAL_FLOAT32;
    }

    /**
     * Fährt die Szene ab.
     *
     * @param convention Tiefenkonvention
     * @param speed      Kamerageschwindigkeit: {@code 0,16} entspricht einer ruhigen Fahrt (ca. 0,5 m/Frame),
     *                   {@code 0,9} einem ruckartigen Schwenk (ca. 3 m/Frame)
     * @param wallHalfWidth halbe Wandbreite, siehe {@link #scene}
     * @param asserted   ob die 70-%-Grenze hart geprüft wird (der Ruckelfall wird nur ausgegeben)
     */
    private static void runScene(Convention convention, double speed, float wallHalfWidth, boolean asserted) {
        List<Occludee> objects = scene(wallHalfWidth);
        int[] all = objects.stream().mapToInt(Occludee::id).toArray();
        HiZOcclusionCuller culler = new HiZOcclusionCuller(W, H, convention);
        int totalDraws = 0;
        int totalObjects = 0;
        double minReduction = 1.0;
        int stragglers = 0;
        int wrongPixels = 0;
        int revealedFrames = 0;
        for (int frame = 0; frame < FRAMES; frame++) {
            float camX = (float) (3.0 * Math.sin(frame * speed));
            float camY = (float) (0.6 * Math.sin(frame * speed * 0.55));
            float[] vp = viewProj(convention, camX, camY, 0.0f, (float) (4.0 * Math.sin(frame * speed * 0.8)));
            SoftwareRenderer renderer = new SoftwareRenderer(W, H, mode(convention), vp, objects);
            FrameStats stats = culler.frame(objects, vp, renderer);
            SoftwareRenderer truth = new SoftwareRenderer(W, H, mode(convention), vp, objects);
            truth.beginFrame();
            truth.draw(all);
            int wrong = 0;
            Set<Integer> visible = new HashSet<>();
            Set<Integer> drawn = new HashSet<>();
            for (int id : stats.drawnIds()) {
                drawn.add(id);
            }
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    if (renderer.id(x, y) != truth.id(x, y)) {
                        wrong++;
                    }
                    if (truth.id(x, y) != 0) {
                        visible.add(truth.id(x, y));
                    }
                }
            }
            System.out.printf("[#1629 CPU] Frame %d: Phase 1 %d, Phase 2 %d, tatsächlich sichtbar %d von %d%n", frame,
                    stats.phase1Drawn(), stats.phase2Drawn(), visible.size(), stats.total());
            assertEquals(frame > 0, stats.hadHistory());
            if (frame == 0) {
                assertEquals(stats.total(), stats.effectiveDrawCalls(), "ohne Verlauf wird alles gezeichnet");
            } else {
                totalDraws += stats.effectiveDrawCalls();
                totalObjects += stats.total();
                minReduction = Math.min(minReduction, stats.drawCallReduction());
                stragglers += stats.phase2Drawn();
                if (stats.phase2Drawn() > 0) {
                    revealedFrames++;
                }
            }
            wrongPixels += wrong;
            assertTrue(drawn.containsAll(visible), "alle im Bild sichtbaren Objekte wurden gezeichnet (Frame " + frame
                    + ")");
            assertEquals(0, wrong, "Frame " + frame + ": Fehlaussortierung (Pixel mit falscher Objekt-ID)");
            assertEquals(stats.total() - stats.effectiveDrawCalls(), stats.culled());
        }
        double reduction = 1.0 - (double) totalDraws / totalObjects;
        System.out.printf("[#1629 CPU] %s: %d Objekte, Draw-Call-Reduktion im Mittel %.1f %% (min. %.1f %%), "
                        + "%d Nachzügler in %d Frames, %d falsch aussortierte Pixel%n", convention, objects.size(),
                reduction * 100.0, minReduction * 100.0, stragglers, revealedFrames, wrongPixels);
        assertEquals(0, wrongPixels);
        if (wallHalfWidth < 10f) {
            assertTrue(stragglers > 0, "Kamerabewegung enthüllt Nachzügler, die Phase 2 ohne Popping nachzeichnet");
        }
        if (asserted) {
            assertTrue(reduction >= 0.70, "mittlere Reduktion " + reduction);
            assertTrue(minReduction >= 0.70, "minimale Reduktion " + minReduction);
        }
    }

    @Test
    void occludedInteriorBehindWallSavesAtLeastSeventyPercentOfDrawCallsWithoutMisCullsUnderReversedZ() {
        runScene(Convention.REVERSED_Z, 0.16, 14f, true);
    }

    @Test
    void sameHoldsForConventionalDepth() {
        runScene(Convention.STANDARD, 0.16, 14f, true);
    }

    @Test
    void jerkyCameraNeverCausesPoppingEvenWhenTheSavingsShrink() {
        runScene(Convention.REVERSED_Z, 0.9, 8f, false);
    }

    @Test
    void stragglersRevealedBesideTheWallAreRedrawnInPhaseTwoWithoutPopping() {
        runScene(Convention.REVERSED_Z, 0.16, 8f, false);
    }

    @Test
    void tightlyPackedVisibleObjectsAreNeverCulled() {
        // Kein Verdecker: alles liegt frei im Bild -> nichts darf aussortiert werden.
        List<Occludee> objects = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            float x = -9f + (i % 10) * 2f;
            float y = -4f + (i / 10) * 2.5f;
            objects.add(new Occludee(i + 1, new float[]{x - 0.5f, y - 0.5f, -20f - i * 0.1f},
                    new float[]{x + 0.5f, y + 0.5f, -19f - i * 0.1f}));
        }
        HiZOcclusionCuller culler = new HiZOcclusionCuller(W, H, Convention.REVERSED_Z);
        float[] vp = viewProj(Convention.REVERSED_Z, 0f, 0f, 0f, 0f);
        for (int frame = 0; frame < 4; frame++) {
            FrameStats stats = culler.frame(objects, vp,
                    new SoftwareRenderer(W, H, DepthMode.REVERSED_FLOAT32, vp, objects));
            assertEquals(0, stats.culled());
        }
        culler.reset();
        assertFalse(culler.frame(objects, vp, new SoftwareRenderer(W, H, DepthMode.REVERSED_FLOAT32, vp, objects))
                .hadHistory());
    }
}
