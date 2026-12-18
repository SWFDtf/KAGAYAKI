package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.PoseSource;
import de.swfdtf.graphics.SkeletonAsset;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für Animations-Graph-Editor, Live-Austausch und Debugger ({@code #4838}, {@code #4839}). */
class AnimGraphEditorTest {

    @TempDir
    Path dir;

    /** Chain {@code root → upper → lower → hand}; die Bind-Pose verschiebt nur in X, damit Y/Z frei kodieren. */
    private static SkeletonAsset skeleton() {
        float[] bind = new float[4 * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < 4; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o] = i == 0 ? 0f : 1f;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("chain", new String[] {"root", "upper", "lower", "hand"}, new int[] {-1, 0, 1, 2},
                bind, null);
    }

    /** Clip, dessen Pose die Bind-Pose mit {@code ty = 1} an einem Bone ist (kodiert das Gewicht in {@code ty}). */
    private static PoseSource marker(SkeletonAsset skeleton, int bone) {
        return new PoseSource() {
            @Override
            public float duration() {
                return 1f;
            }

            @Override
            public int boneCount() {
                return skeleton.boneCount();
            }

            @Override
            public void sample(float time, PoseBuffer out, int pose) {
                out.setBindPose(pose);
                out.set(PoseBuffer.TY, pose, bone, 1f);
            }
        };
    }

    private static Function<String, PoseSource> clips(SkeletonAsset skeleton) {
        return name -> {
            int bone = "ABCD".indexOf(name);
            return name.length() == 1 && bone >= 0 ? marker(skeleton, bone) : null;
        };
    }

    private static AnimGraphDocument locomotion() {
        AnimGraphDocument doc = new AnimGraphDocument();
        doc.parameter("speed", 0f).parameter("moving", 0f);
        doc.addClip("clipA", "A", 1f, true, 20, 20);
        doc.addClip("clipB", "B", 1f, true, 20, 100);
        doc.addClip("clipC", "C", 1f, true, 20, 180);
        doc.addClip("clipD", "D", 1f, true, 20, 260);
        AnimGraphDocument.Node move = doc.addBlendSpace("move", "speed", 220, 100);
        move.entries.add(new AnimGraphDocument.BlendEntry("clipC", 2f));
        move.entries.add(new AnimGraphDocument.BlendEntry("clipA", 0f));
        move.entries.add(new AnimGraphDocument.BlendEntry("clipB", 1f));
        AnimGraphDocument.Node loco = doc.addStateMachine("loco", 0.4f, 420, 100);
        loco.states.add(new AnimGraphDocument.State("Idle", "clipD"));
        loco.states.add(new AnimGraphDocument.State("Move", "move"));
        loco.defaultState = "Idle";
        AnimGraphDocument.Transition up = new AnimGraphDocument.Transition("Idle", "Move");
        up.conditions.add(new AnimGraphDocument.Condition("moving", AnimGraphDocument.Op.GT, 0.5f));
        AnimGraphDocument.Transition down = new AnimGraphDocument.Transition("Move", "Idle");
        down.conditions.add(new AnimGraphDocument.Condition("moving", AnimGraphDocument.Op.LE, 0.5f));
        loco.transitions.add(up);
        loco.transitions.add(down);
        doc.output = "loco";
        return doc;
    }

    @Test
    void weightBarsMatchTheRuntimePoseWithinOneThousandthEveryTick() {
        SkeletonAsset skeleton = skeleton();
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 2, locomotion());
        int a = host.addCharacter();
        int b = host.addCharacter();
        AnimGraphDebugView view = new AnimGraphDebugView(host, a);
        view.layout(new Rect2f(0, 0, 300, 400));
        assertEquals(List.of("clipA", "clipB", "clipC", "clipD"), view.clipIds());

        double maxError = 0;
        int fading = 0;
        int mixed = 0;
        int checked = 0;
        for (int tick = 0; tick < 300; tick++) {
            float t = tick / 300f;
            host.setInput(a, "speed", 2f * (t < 0.5f ? t * 2f : 2f - t * 2f));
            host.setInput(a, "moving", tick >= 30 && tick < 170 ? 1f : 0f);
            host.setInput(b, "speed", 1.2f);
            host.setInput(b, "moving", tick >= 80 && tick < 120 ? 1f : 0f);
            host.update(1f / 60f);
            for (int c : new int[] {a, b}) {
                view.selectCharacter(c);
                view.update(0.0);
                float sum = 0f;
                for (int bone = 0; bone < 4; bone++) {
                    float shown = view.clipBar(new String[] {"clipA", "clipB", "clipC", "clipD"}[bone]).getValue();
                    float runtime = host.output(c, PoseBuffer.TY, bone);
                    maxError = Math.max(maxError, Math.abs(shown - runtime));
                    assertEquals(runtime, shown, 1e-3f, "Tick " + tick + " Charakter " + c + " Clip " + bone);
                    sum += shown;
                    checked++;
                }
                assertEquals(1f, sum, 1e-3f, "Gewichte summieren sich zu 1");
                AnimGraphDocument.MachineState m = view.frame().machines().get(0);
                if (m.previous() != null && m.progress() > 0.05f && m.progress() < 0.95f) {
                    fading++;
                    assertEquals(m.progress(), view.transitionBar("loco").getValue(), 1e-6f);
                }
                float wa = view.clipBar("clipA").getValue();
                if (wa > 0.05f && wa < 0.95f) {
                    mixed++;
                }
            }
        }
        System.out.printf("AnimGraphDebugView: %d Gewichtswerte geprüft, größte Abweichung zur Laufzeit %.2e%n",
                checked, maxError);
        assertTrue(fading > 20, "Übergänge wurden nicht beobachtet: " + fading);
        assertTrue(mixed > 20, "Blend-Space-Mischung wurde nicht beobachtet: " + mixed);
        assertTrue(maxError <= 1e-3);
    }

    @Test
    void debugViewShowsActiveStatesAndTransitionProgress() {
        SkeletonAsset skeleton = skeleton();
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 1, locomotion());
        int c = host.addCharacter();
        AnimGraphDebugView view = new AnimGraphDebugView(host, c);
        host.update(0.016f);
        view.refresh();
        assertEquals("loco: Idle", view.machineText("loco"));
        host.setInput(c, "moving", 1f);
        host.update(0.016f);
        host.update(0.1f);
        view.refresh();
        assertEquals("loco: Idle -> Move 25 %", view.machineText("loco"));
        assertEquals(0.25f, view.transitionBar("loco").getValue(), 1e-4f);
        host.update(0.4f);
        view.refresh();
        assertEquals("loco: Move", view.machineText("loco"));
        assertEquals(1f, view.transitionBar("loco").getValue(), 0f);
    }

    /** Läuft als Spiel-Schleife auf einem eigenen Thread. */
    private static Thread gameLoop(AnimGraphLiveHost host, AtomicBoolean running) {
        Thread t = new Thread(() -> {
            while (running.get()) {
                host.update(1f / 60f);
                try {
                    Thread.sleep(2);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "game-loop");
        t.setDaemon(true);
        t.start();
        return t;
    }

    private static AnimGraphDocument runDoc() {
        AnimGraphDocument doc = new AnimGraphDocument();
        doc.parameter("speed", 0f);
        doc.addClip("idle", "A", 1f, true, 10, 10);
        doc.addClip("run", "B", 1f, true, 10, 90);
        AnimGraphDocument.Node m = doc.addStateMachine("m", 0.1f, 200, 50);
        m.states.add(new AnimGraphDocument.State("Idle", "idle"));
        m.states.add(new AnimGraphDocument.State("Run", "run"));
        AnimGraphDocument.Transition t = new AnimGraphDocument.Transition("Idle", "Run");
        t.conditions.add(new AnimGraphDocument.Condition("speed", AnimGraphDocument.Op.GT, 1.0f));
        m.transitions.add(t);
        doc.output = "m";
        return doc;
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition, String what)
            throws InterruptedException {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Zeitüberschreitung: " + what);
            }
            Thread.sleep(2);
        }
    }

    @Test
    void changingATransitionConditionTakesEffectInTheRunningGameAfterSaveWithoutRestart() throws Exception {
        SkeletonAsset skeleton = skeleton();
        Path file = dir.resolve("hero.kaganim");
        AnimGraphDocument doc = runDoc();
        doc.save(file);
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 1, doc);
        int hero = host.addCharacter();
        host.setInput(hero, "speed", 0.7f);
        AnimGraphEditor editor = new AnimGraphEditor(AnimGraphDocument.load(file), file, host);
        editor.layout(new Rect2f(0, 0, 900, 500));
        editor.selectCharacter(hero);

        AtomicBoolean running = new AtomicBoolean(true);
        Thread loop = gameLoop(host, running);
        try {
            waitUntil(() -> host.ticks() > 30, "Spiel läuft");
            // Bedingung speed > 1.0, Geschwindigkeit 0.7: bleibt im Zustand Idle (Clip A)
            assertEquals(1f, host.output(hero, PoseBuffer.TY, 0), 1e-4f);
            assertEquals(0f, host.output(hero, PoseBuffer.TY, 1), 1e-4f);
            long ticksBefore = host.ticks();
            int generationBefore = host.generation();
            var runtimeBefore = host.runtime();

            editor.setCondition("m", 0, 0, "speed", AnimGraphDocument.Op.GT, 0.5f);
            assertTrue(editor.isDirty());
            assertTrue(editor.save(), editor.problems().toString());
            assertFalse(editor.isDirty());
            assertTrue(Files.readString(file).contains("\"value\": 0.5"), "Datei enthält die neue Bedingung");

            waitUntil(() -> host.output(hero, PoseBuffer.TY, 1) > 0.999f, "Zustand Run nach dem Speichern");
            assertEquals(0f, host.output(hero, PoseBuffer.TY, 0), 1e-3f);
            assertEquals(generationBefore + 1, host.generation(), "genau ein Austausch");
            assertTrue(host.ticks() > ticksBefore, "Spiel-Schleife lief ohne Unterbrechung weiter");
            assertTrue(host.runtime() != runtimeBefore, "neue Laufzeit, derselbe Host und derselbe Charakter");
            assertEquals(1, host.runtime().characterCount());
            assertEquals(0.7f, host.runtime().parameter(hero, host.compiled().parameter("speed")), 0f);
            editor.debugView().refresh();
            assertEquals("m: Run", editor.debugView().machineText("m"));
        } finally {
            running.set(false);
            loop.join(2_000);
        }
    }

    @Test
    void anInvalidSaveIsRejectedAndTheOldGraphKeepsRunning() throws Exception {
        SkeletonAsset skeleton = skeleton();
        Path file = dir.resolve("bad.kaganim");
        AnimGraphDocument doc = runDoc();
        doc.save(file);
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 1, doc);
        host.addCharacter();
        AnimGraphEditor editor = new AnimGraphEditor(AnimGraphDocument.load(file), file, host);
        editor.setCondition("m", 0, 0, "gibtEsNicht", AnimGraphDocument.Op.GT, 3f);
        assertFalse(editor.save());
        assertTrue(editor.problems().get(0).contains("gibtEsNicht"), editor.problems().toString());
        assertEquals(1, host.generation());
        assertTrue(Files.readString(file).contains("\"speed\""), "Datei blieb unverändert");
        assertFalse(Files.readString(file).contains("gibtEsNicht"));
        host.update(0.016f);
        assertEquals(1f, host.output(0, PoseBuffer.TY, 0), 1e-4f);

        // kaputte Datei auf der Platte: reload meldet den Fehler, der alte Graph läuft weiter
        Files.writeString(file, "{ das ist kein JSON");
        assertFalse(host.reload(file));
        assertNotNull(host.lastError());
        host.update(0.016f);
        assertEquals(1, host.generation());
    }

    @Test
    void stateAndParametersSurviveTheSwapWithoutACrossfadeGlitch() throws Exception {
        SkeletonAsset skeleton = skeleton();
        AnimGraphDocument doc = runDoc();
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 1, doc);
        int hero = host.addCharacter();
        host.setInput(hero, "speed", 2f);
        for (int i = 0; i < 20; i++) {
            host.update(1f / 60f);
        }
        assertEquals(1f, host.output(hero, PoseBuffer.TY, 1), 1e-4f);
        // gleiche Struktur, aber andere Überblendzeit: Zustand Run bleibt, keine neue Überblendung
        AnimGraphDocument changed = AnimGraphDocument.fromJson(doc.toJson());
        changed.node("m").crossfade = 0.9f;
        host.reload(changed);
        host.update(1f / 60f);
        assertEquals(2, host.generation());
        assertEquals(1f, host.output(hero, PoseBuffer.TY, 1), 1e-4f);
        assertEquals(0f, host.output(hero, PoseBuffer.TY, 0), 1e-4f);
        assertEquals("Run", host.debugFrame(hero).machines().get(0).current());
    }

    @Test
    void ikNodeDrivesTheEndEffectorOntoTheTargetFromDocumentParameters() {
        SkeletonAsset skeleton = skeleton();
        AnimGraphDocument doc = new AnimGraphDocument();
        doc.parameter("tx", 1.0f).parameter("ty", 1.2f).parameter("tz", 0.3f).parameter("ikWeight", 1f);
        doc.addClip("pose", "A", 0f, false, 10, 10);
        doc.addIk("reach", "pose", "upper", "lower", "hand", "tx", "ty", "tz", "ikWeight", 200, 10);
        doc.output = "reach";
        // „A“ setzt ty(root) = 1; für die Zielprüfung genügt die Differenz zur Bind-Verschiebung der Wurzel
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 1, doc);
        int c = host.addCharacter();
        host.update(1f / 60f);
        float[] joints = host.jointPositions(c);
        float rootY = joints[1];
        assertEquals(1f, rootY, 1e-5f);
        float dx = joints[9] - 1.0f;
        float dy = joints[10] - 1.2f;
        float dz = joints[11] - 0.3f;
        assertEquals(0f, (float) Math.sqrt(dx * dx + dy * dy + dz * dz), 2e-3f, "Hand liegt auf dem Ziel");
        // Gewicht 0: unveränderte Eingangspose (Hand bei x = 3)
        host.setInput(c, "ikWeight", 0f);
        host.update(1f / 60f);
        assertEquals(3f, host.jointPositions(c)[9], 1e-5f);
    }

    @Test
    void editorSelectsAndDragsNodesAndPersistsThePosition() throws Exception {
        SkeletonAsset skeleton = skeleton();
        Path file = dir.resolve("loco.kaganim");
        AnimGraphDocument doc = locomotion();
        doc.save(file);
        AnimGraphLiveHost host = new AnimGraphLiveHost(skeleton, clips(skeleton), 1, doc);
        host.addCharacter();
        AnimGraphEditor editor = new AnimGraphEditor(doc, file, host);
        editor.layout(new Rect2f(10, 20, 1000, 500));

        Rect2f box = editor.nodeBounds("loco");
        assertEquals(10 + 420, box.x(), 1e-3f);
        assertEquals(20 + 100, box.y(), 1e-3f);
        float cx = box.x() + 20;
        float cy = box.y() + 10;
        assertTrue(editor.dispatchMouseDown(cx, cy, 0));
        assertEquals("loco", editor.selectedNode());
        editor.dispatchMouseMove(cx + 60, cy + 90);
        assertTrue(editor.dispatchMouseUp(cx + 60, cy + 90, 0));
        assertEquals(480, doc.node("loco").x, 1e-3);
        assertEquals(190, doc.node("loco").y, 1e-3);
        assertTrue(editor.isDirty());
        assertEquals(10 + 480, editor.nodeBounds("loco").x(), 1e-3f);

        // Klick ins Leere hebt die Auswahl auf; der Debug-Bereich liegt rechts im Editor
        editor.dispatchMouseDown(500, 400, 0);
        editor.dispatchMouseUp(500, 400, 0);
        assertEquals(null, editor.selectedNode());
        assertEquals(10 + 1000 - AnimGraphEditor.DEBUG_WIDTH, editor.debugView().getBounds().x(), 1e-3f);

        assertTrue(editor.save());
        assertEquals(480, AnimGraphDocument.load(file).node("loco").x, 1e-3);
        assertEquals(4, editor.previewJoints().length / 3);
        editor.selectCharacter(0);
        assertEquals(0, editor.debugView().character());
    }

    @Test
    void documentValidationAndFileLimits() throws IOException {
        SkeletonAsset skeleton = skeleton();
        Function<String, PoseSource> clips = clips(skeleton);
        AnimGraphDocument doc = locomotion();
        assertEquals(List.of(), doc.validate(skeleton, clips));
        assertEquals(doc.toJson(), AnimGraphDocument.fromJson(doc.toJson()).toJson());

        AnimGraphDocument broken = AnimGraphDocument.fromJson(doc.toJson());
        broken.node("loco").states.get(0).node = "move";
        broken.node("move").entries.get(0).node = "loco";
        assertTrue(broken.validate(skeleton, clips).stream().anyMatch(e -> e.contains("Zyklus")));
        broken.output = "ghost";
        assertTrue(broken.validate(skeleton, clips).stream().anyMatch(e -> e.contains("Ausgabeknoten")));
        AnimGraphDocument unknownClip = AnimGraphDocument.fromJson(doc.toJson());
        unknownClip.node("clipA").clip = "Nope";
        assertThrows(IllegalArgumentException.class, () -> unknownClip.compile(skeleton, clips));

        assertThrows(IllegalArgumentException.class, () -> AnimGraphDocument.fromJson("[1,2,3]"));
        assertThrows(IllegalArgumentException.class, () -> AnimGraphDocument.fromJson("null"));
        Path huge = dir.resolve("huge.kaganim");
        Files.write(huge, new byte[AnimGraphDocument.MAX_FILE_BYTES + 1]);
        assertThrows(IOException.class, () -> AnimGraphDocument.load(huge));
        assertTrue(doc.removeNode("clipD"));
        assertEquals(1, doc.node("loco").states.size());
    }
}
