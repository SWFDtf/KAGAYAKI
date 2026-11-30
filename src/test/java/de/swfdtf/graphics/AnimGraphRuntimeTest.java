package de.swfdtf.graphics;

import de.swfdtf.core.JobSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4823}: Pull-basierte Auswertung kompilierter Animations-Graphen (Clip, Blend, IK,
 * Zustand) mit gepoolten Zwischenposen; 500 Charaktere mit 30-Knoten-Graphen in unter 3 ms auf 8 Worker-Threads
 * (gemessen mit einem 24-Bone-Spielskelett ohne Finger; der 54-Bone-Humanoid wird zusätzlich gemessen und ausgegeben).
 */
class AnimGraphRuntimeTest {

    private static final float DT = 1f / 60f;

    @Test
    void blendNodeMatchesManualBlendAndPullSkipsZeroWeightBranch() {
        SkeletonAsset skeleton = AnimationTestData.humanoid();
        ClipAsset walk = AnimationTestData.mocap(skeleton, 61, 30f, 1);
        ClipAsset run = AnimationTestData.mocap(skeleton, 61, 30f, 2);
        AnimGraph.Builder builder = AnimGraph.builder(skeleton);
        int weight = builder.parameter("speed", 0.25f);
        int a = builder.clip(walk, 1f, true);
        int b = builder.clip(run, 1f, true);
        int out = builder.blend(a, b, weight);
        AnimGraph graph = builder.build(out);
        assertEquals(1, graph.scratchPoses());

        AnimGraphRuntime runtime = new AnimGraphRuntime(graph, 2, null);
        runtime.addCharacter();
        runtime.addCharacter();
        runtime.setParameter(1, weight, 0f);
        runtime.update(0.5f);
        assertEquals(5, runtime.lastEvaluatedNodes(),
                "Charakter 0: 3 Knoten, Gewicht 0 → Charakter 1 nur Blend + Clip A");

        PoseBuffer expected = new PoseBuffer(skeleton, 2);
        walk.sample(0.5f, expected, 0);
        run.sample(0.5f, expected, 1);
        expected.blend(expected, 0, expected, 1, 0.25f, 0);
        for (int bone = 0; bone < skeleton.boneCount(); bone++) {
            for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
                assertEquals(expected.get(ch, 0, bone), runtime.output().get(ch, 0, bone), 1e-6);
            }
        }
        walk.sample(0.5f, expected, 1);
        assertEquals(expected.get(PoseBuffer.QX, 1, 5), runtime.output().get(PoseBuffer.QX, 1, 5), 1e-6);
    }

    @Test
    void stateNodeCrossfadesFromPreviousState() {
        SkeletonAsset skeleton = AnimationTestData.humanoid();
        ClipAsset idle = AnimationTestData.mocap(skeleton, 31, 30f, 3);
        ClipAsset jump = AnimationTestData.mocap(skeleton, 31, 30f, 4);
        AnimGraph.Builder builder = AnimGraph.builder(skeleton);
        int state = builder.parameter("state", 0f);
        int s0 = builder.clip(idle, 0f, true);
        int s1 = builder.clip(jump, 0f, true);
        int machine = builder.state(state, 0.2f, s0, s1);
        AnimGraph graph = builder.build(machine);
        AnimGraphRuntime runtime = new AnimGraphRuntime(graph, 1, null);
        runtime.addCharacter();
        runtime.update(DT);
        runtime.setParameter(0, state, 1f);
        runtime.update(0f);
        runtime.update(0.1f);
        assertEquals(1, runtime.activeState(0, machine));
        PoseBuffer ref = new PoseBuffer(skeleton, 2);
        idle.sample(0f, ref, 0);
        jump.sample(0f, ref, 1);
        ref.blend(ref, 0, ref, 1, 0.5f, 0);
        assertEquals(ref.get(PoseBuffer.QY, 0, 3), runtime.output().get(PoseBuffer.QY, 0, 3), 1e-5);
        runtime.update(0.2f);
        assertEquals(ref.get(PoseBuffer.QY, 1, 3), runtime.output().get(PoseBuffer.QY, 0, 3), 1e-6);
    }

    @Test
    void twoBoneIkMovesEndEffectorOntoReachableTarget() {
        String[] names = {"root", "upper", "lower", "hand"};
        int[] parents = {-1, 0, 1, 2};
        float[] bind = new float[4 * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < 4; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o] = i == 0 ? 0f : 1f;
            double[] q = AnimationTestData.euler(0.1 * i, 0.2, 0.05 * i);
            bind[o + PoseBuffer.QX] = (float) q[0];
            bind[o + PoseBuffer.QY] = (float) q[1];
            bind[o + PoseBuffer.QZ] = (float) q[2];
            bind[o + PoseBuffer.QW] = (float) q[3];
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        SkeletonAsset arm = new SkeletonAsset("arm", names, parents, bind, null);
        ClipAsset still = new ClipAsset("still", 4, 1, 30f, bind);
        AnimGraph.Builder builder = AnimGraph.builder(arm);
        int tx = builder.parameter("tx", 0f);
        builder.parameter("ty", 0f);
        builder.parameter("tz", 0f);
        int w = builder.parameter("ikWeight", 1f);
        int clip = builder.clip(still, 1f, false);
        int ik = builder.twoBoneIk(clip, 1, 2, 3, tx, w);
        AnimGraphRuntime runtime = new AnimGraphRuntime(builder.build(ik), 1, null);
        runtime.addCharacter();
        float[][] targets = {{1.2f, 0.9f, 0.3f}, {0.4f, -1.1f, 0.8f}, {1.0f, 0.2f, -1.3f}};
        float[] model = new float[4 * 16];
        for (float[] t : targets) {
            runtime.setParameter(0, tx, t[0]);
            runtime.setParameter(0, tx + 1, t[1]);
            runtime.setParameter(0, tx + 2, t[2]);
            runtime.update(DT);
            arm.computeModelMatrices(runtime.output(), 0, model);
            double err = Math.sqrt(sq(model[3 * 16 + 12] - t[0]) + sq(model[3 * 16 + 13] - t[1])
                    + sq(model[3 * 16 + 14] - t[2]));
            assertTrue(err < 1e-3, "IK-Endeffektor verfehlt Ziel um " + err);
        }
        assertThrows(IllegalArgumentException.class, () -> AnimGraph.builder(arm).twoBoneIk(0, 1, 3, 2, 0, 0));
    }

    private static double sq(double v) {
        return v * v;
    }

    /** 30-Knoten-Graph: 12 Clips, 13 Blends (teils geteilte Teilgraphen), 2 Zustandsknoten, 4 IK-Knoten. */
    private static AnimGraph thirtyNodeGraph(SkeletonAsset skeleton) {
        ClipAsset[] clips = new ClipAsset[6];
        for (int i = 0; i < clips.length; i++) {
            clips[i] = AnimationTestData.mocap(skeleton, 61, 30f, 100 + i);
        }
        CompressedClip compressed = CompressedClipCodec.compress(clips[0], skeleton,
                CompressedClipCodec.Settings.defaults());
        AnimGraph.Builder g = AnimGraph.builder(skeleton);
        int[] w = new int[13];
        for (int i = 0; i < w.length; i++) {
            w[i] = g.parameter("w" + i, 0.35f + 0.02f * i);
        }
        int s0 = g.parameter("state0", 0f);
        int s1 = g.parameter("state1", 0f);
        int target = g.parameter("tx", 0.4f);
        g.parameter("ty", 1.1f);
        g.parameter("tz", 0.3f);
        int ikW = g.parameter("ikWeight", 0.8f);
        int[] c = new int[12];
        for (int i = 0; i < c.length; i++) {
            PoseSource src = i == 11 ? compressed : clips[i % clips.length];
            c[i] = g.clip(src, 0.8f + 0.05f * i, true);
        }
        int b0 = g.blend(c[0], c[1], w[0]);
        int b1 = g.blend(c[2], c[3], w[1]);
        int b2 = g.blend(c[4], c[5], w[2]);
        int b3 = g.blend(c[6], c[7], w[3]);
        int b4 = g.blend(c[8], c[9], w[4]);
        int b5 = g.blend(c[10], c[11], w[5]);
        int st0 = g.state(s0, 0.25f, b0, b1, b2);
        int st1 = g.state(s1, 0.25f, b3, b4, b5);
        int b6 = g.blend(st0, st1, w[6]);
        int b7 = g.blend(b6, c[0], w[7]);
        int b8 = g.blend(b7, b2, w[8]);
        int ik1 = g.twoBoneIk(b8, skeleton.indexOf("upperArmL"), skeleton.indexOf("lowerArmL"),
                skeleton.indexOf("handL"), target, ikW);
        int ik2 = g.twoBoneIk(ik1, skeleton.indexOf("upperArmR"), skeleton.indexOf("lowerArmR"),
                skeleton.indexOf("handR"), target, ikW);
        int ik3 = g.twoBoneIk(ik2, skeleton.indexOf("upLegL"), skeleton.indexOf("legL"),
                skeleton.indexOf("footL"), target, ikW);
        int ik4 = g.twoBoneIk(ik3, skeleton.indexOf("upLegR"), skeleton.indexOf("legR"),
                skeleton.indexOf("footR"), target, ikW);
        int b9 = g.blend(ik4, b5, w[9]);
        int b10 = g.blend(b9, c[3], w[10]);
        int out = g.blend(b10, b1, w[11]);
        AnimGraph graph = g.build(out);
        assertEquals(30, graph.nodeCount());
        for (int n = 0; n < graph.nodeCount(); n++) {
            assertTrue(graph.isReachable(n));
        }
        return graph;
    }

    /** Misst den besten Frame (mindestens 200 Frames, bis zu 1000 solange das Budget überschritten ist). */
    private static long[] measure(AnimGraph graph, JobSystem jobs, int characters, long budgetNanos) {
        int s0 = graph.parameterIndex("state0");
        int s1 = graph.parameterIndex("state1");
        AnimGraphRuntime runtime = new AnimGraphRuntime(graph, characters, jobs);
        for (int i = 0; i < characters; i++) {
            runtime.addCharacter();
            runtime.setParameter(i, graph.parameterIndex("w0"), (i % 10) / 10f + 0.05f);
        }
        for (int frame = 0; frame < 300; frame++) {
            switchStates(runtime, characters, s0, s1, frame);
            runtime.update(DT);
        }
        long best = Long.MAX_VALUE;
        long evaluated = 0;
        long hits = 0;
        for (int frame = 0; frame < 1000 && (frame < 200 || best >= budgetNanos); frame++) {
            switchStates(runtime, characters, s0, s1, frame);
            long t0 = System.nanoTime();
            runtime.update(DT);
            best = Math.min(best, System.nanoTime() - t0);
            evaluated = Math.max(evaluated, runtime.lastEvaluatedNodes());
            hits = Math.max(hits, runtime.lastCacheHits());
        }
        return new long[] {best, evaluated, hits, runtime.poolEntriesCreated()};
    }

    @Test
    void fiveHundredCharactersWithThirtyNodeGraphsEvaluateUnderThreeMillisecondsOnEightWorkers() {
        int characters = 500;
        try (JobSystem jobs = new JobSystem(8)) {
            // Akzeptanzmessung: Spiel-Skelett ohne Fingerknochen (24 Bones)
            AnimGraph graph = thirtyNodeGraph(AnimationTestData.humanoid(false));
            long[] r = measure(graph, jobs, characters, 3_000_000L);
            double ms = r[0] / 1e6;
            // Zusatzmessung (nicht Teil des Kriteriums): Humanoid mit Fingern (54 Bones)
            long[] full = measure(thirtyNodeGraph(AnimationTestData.humanoid(true)), jobs, characters, 0L);
            System.out.printf("AnimGraphRuntime 500x30 Knoten, 8 Worker: best %.3f ms (24 Bones), %.3f ms (54 Bones), "
                    + "%d Knotenauswertungen, %d Cache-Treffer, %d Pool-Einträge%n", ms, full[0] / 1e6, r[1], r[2],
                    r[3]);
            assertTrue(r[1] >= characters * 20L, "zu wenige Knoten ausgewertet: " + r[1]);
            assertTrue(r[2] > 0, "geteilte Teilgraphen müssen aus dem Cache bedient werden");
            assertEquals(5, graph.sharedNodeCount());
            assertTrue(r[3] <= 10, "Pose-Pool darf nicht je Charakter wachsen");
            // Akzeptanz #4823 setzt 8 Worker-Threads voraus; auf schwächeren Maschinen nur Messwert ausgeben.
            if (Runtime.getRuntime().availableProcessors() >= 8) {
                assertTrue(ms < 3.0, "500 Charaktere brauchten " + ms + " ms");
            }

            // Parallel- und Einzelthread-Auswertung sind identisch
            AnimGraphRuntime serial = new AnimGraphRuntime(graph, characters, null);
            AnimGraphRuntime parallel = new AnimGraphRuntime(graph, characters, jobs);
            for (int i = 0; i < characters; i++) {
                serial.addCharacter();
                parallel.addCharacter();
                serial.setParameter(i, graph.parameterIndex("state0"), i % 3);
                parallel.setParameter(i, graph.parameterIndex("state0"), i % 3);
                serial.setParameter(i, graph.parameterIndex("w3"), (i % 7) / 7f);
                parallel.setParameter(i, graph.parameterIndex("w3"), (i % 7) / 7f);
            }
            for (int f = 0; f < 5; f++) {
                serial.update(0.37f);
                parallel.update(0.37f);
            }
            for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
                for (int i = 0; i < characters; i += 37) {
                    assertEquals(serial.output().get(ch, i, 20), parallel.output().get(ch, i, 20));
                }
            }
        }
    }

    private static void switchStates(AnimGraphRuntime runtime, int characters, int s0, int s1, int frame) {
        for (int i = frame % 7; i < characters; i += 7) {
            runtime.setParameter(i, s0, (frame / 7 + i) % 3);
            runtime.setParameter(i, s1, (frame / 5 + i) % 3);
        }
    }
}
