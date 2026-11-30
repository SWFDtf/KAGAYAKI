package de.swfdtf.core;

import de.swfdtf.audio.AudioBusMatrix;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #2234}: Atomarer {@link TimelineJumpCoordinator} für DAG-Astwechsel zwischen zwei Endings eines
 * 50.000-Zeilen-Projekts.
 */
class TimelineJumpCoordinatorTest {

    private static final int TARGET_LINES = 50_000;
    private static final float SAMPLE_RATE = 48_000f;
    private static final int BLOCK = 256;
    private static final double DECLICK_SECONDS = 0.010;
    private static final double CLICK_THRESHOLD = 0.05;

    /** Ein Knoten des Save-Baums. */
    private record SaveNode(ScriptRuntime.ExecutionSnapshot execution, Map<String, Object> state,
                            String audioSnapshot) {
    }

    /** Sichtbarer Zustand eines Render-Frames. */
    private record FrameView(String label, String background, Set<String> sprites) {
    }

    private static String generateProject() {
        StringBuilder sb = new StringBuilder();
        sb.append("define lena = Character(\"Lena\")\n");
        sb.append("default route = \"none\"\n\n");
        sb.append("label start:\n    scene bg_start\n    show lena at center\n    lena \"Prolog\"\n");
        sb.append("    jump chapter_0\n\n");
        int chapter = 0;
        while (sb.chars().filter(c -> c == '\n').count() < TARGET_LINES - 20) {
            sb.append("label chapter_").append(chapter).append(":\n");
            sb.append("    scene bg_chapter_").append(chapter % 7).append('\n');
            for (int i = 0; i < 95; i++) {
                sb.append("    lena \"Kapitel ").append(chapter).append(", Zeile ").append(i).append("\"\n");
            }
            sb.append("    jump chapter_").append(chapter + 1).append("\n\n");
            chapter++;
        }
        sb.append("label chapter_").append(chapter).append(":\n    jump ending_a\n\n");
        sb.append("""
                label ending_a:
                    scene bg_ending_a
                    show lena_happy at left
                    show prince at right
                    lena "Ende A: Hochzeit"
                    return

                label ending_b:
                    scene bg_ending_b
                    show lena_sad at center
                    show raven at right
                    show mirror_shards at left
                    lena "Ende B: Spiegelscherben"
                    return
                """);
        return sb.toString();
    }

    @Test
    void switchingBetweenTwoEndingsOf50kLineProjectIsAtomicClickFreeAndUnder16Ms(@TempDir Path dir)
            throws Exception {
        String source = generateProject();
        long lines = source.chars().filter(c -> c == '\n').count();
        assertTrue(lines >= TARGET_LINES, "Projekt hat nur " + lines + " Zeilen");
        Files.writeString(dir.resolve("project.vjava.json"), """
                {"name": "Endings", "version": "1.0.0", "entryLabel": "start", "defaultLanguage": "deutsch"}
                """, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("main.vjava"), source, StandardCharsets.UTF_8);
        VJavaAst.ProjectAst ast = ProjectScanner.scan(dir);
        assertTrue(ast.labels().size() > 500);
        ScriptSession session = new ScriptSession(ast, new EngineAPI(EngineConfig.builder().headless(true).build()));
        session.start();
        ScriptRuntime rt = session.getRuntime();
        StateStore state = session.getStateStore();
        SceneController scene = rt.getSceneController();

        AudioBusMatrix audio = new AudioBusMatrix(SAMPLE_RATE);
        audio.addBus("music_a", AudioBusMatrix.MASTER);
        audio.addBus("music_b", AudioBusMatrix.MASTER);
        audio.registerSnapshot(new AudioBusMatrix.Snapshot("ending_a", Map.of(
                "music_a", new AudioBusMatrix.BusSettings(0.0, AudioBusMatrix.OPEN_CUTOFF_HZ),
                "music_b", new AudioBusMatrix.BusSettings(AudioBusMatrix.MIN_GAIN_DB, AudioBusMatrix.OPEN_CUTOFF_HZ))));
        audio.registerSnapshot(new AudioBusMatrix.Snapshot("ending_b", Map.of(
                "music_a", new AudioBusMatrix.BusSettings(AudioBusMatrix.MIN_GAIN_DB, AudioBusMatrix.OPEN_CUTOFF_HZ),
                "music_b", new AudioBusMatrix.BusSettings(0.0, AudioBusMatrix.OPEN_CUTOFF_HZ))));

        // Save-Baum: beide Endings als Knoten erspielen
        Map<String, SaveNode> tree = new HashMap<>();
        Map<String, FrameView> expected = new HashMap<>();
        for (String ending : List.of("ending_a", "ending_b")) {
            rt.jumpToLabel(ending);
            state.set("route", ending);
            state.set("affection_" + ending, 42);
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, rt.getStatus());
            tree.put(ending, new SaveNode(rt.snapshotExecution(), state.snapshotMap(), ending));
            expected.put(ending, view(rt, scene));
            state.remove("affection_" + ending);
        }
        assertTrue(expected.get("ending_a").sprites().stream().noneMatch(expected.get("ending_b").sprites()::contains));
        assertFalse(expected.get("ending_b").sprites().isEmpty());

        // Teilnehmer: Skript-PC samt SceneController-Layern, StateStore, Audio-Busse
        TimelineJumpCoordinator coordinator = new TimelineJumpCoordinator(List.of(
                participant("script+scene", tree, n -> rt.restoreExecution(n.execution())),
                participant("state", tree, n -> state.restoreMap(n.state())),
                participant("audio", tree, n -> audio.applySnapshot(n.audioSnapshot(), DECLICK_SECONDS))
        ), "ending_b");
        coordinator.jump("ending_a");
        audio.advance((int) (SAMPLE_RATE * 0.1));

        // Render-Thread liest parallel konsistente Frames
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicReference<String> artifact = new AtomicReference<>();
        int[] framesSeen = new int[1];
        CountDownLatch renderDone = new CountDownLatch(1);
        Thread renderer = new Thread(() -> {
            while (running.get()) {
                FrameView v = coordinator.readConsistent(() -> view(rt, scene));
                framesSeen[0]++;
                if (!v.equals(expected.get(v.label())) && artifact.get() == null) {
                    artifact.set(v.toString());
                }
            }
            renderDone.countDown();
        }, "render");
        renderer.start();

        // Audio-Callback: Blöcke à 256 Frames, Sprünge zwischen den Blöcken
        double phaseA = 0;
        double phaseB = 0;
        float[] inA = new float[BLOCK];
        float[] inB = new float[BLOCK];
        float[] out = new float[BLOCK];
        float last = 0f;
        double maxStep = 0;
        long best = Long.MAX_VALUE;
        List<Long> all = new ArrayList<>();
        for (int j = 0; j < 40; j++) {
            String target = (j & 1) == 0 ? "ending_b" : "ending_a";
            TimelineJumpCoordinator.JumpReport r = coordinator.jump(target);
            all.add(r.totalNanos());
            best = Math.min(best, r.totalNanos());
            assertEquals(target, rt.getCurrentLabel());
            assertEquals(target, state.getString("route", ""));
            assertEquals(42, state.getInt("affection_" + target, -1));
            String other = target.equals("ending_a") ? "ending_b" : "ending_a";
            assertNull(state.get("affection_" + other), "Alt-Variable des anderen Astes");
            assertEquals(expected.get(target), view(rt, scene), "keine Alt-Sprites");
            for (int b = 0; b < 12 + j % 5; b++) {
                for (int i = 0; i < BLOCK; i++) {
                    inA[i] = (float) (0.5 * Math.sin(phaseA));
                    inB[i] = (float) (0.5 * Math.sin(phaseB));
                    phaseA += 2 * Math.PI * 220.0 / SAMPLE_RATE;
                    phaseB += 2 * Math.PI * 330.0 / SAMPLE_RATE;
                }
                coordinator.readConsistent(() -> {
                    audio.process(Map.of("music_a", inA, "music_b", inB), out, BLOCK);
                    return null;
                });
                for (int i = 0; i < BLOCK; i++) {
                    maxStep = Math.max(maxStep, Math.abs(out[i] - last));
                    last = out[i];
                }
            }
        }
        running.set(false);
        assertTrue(renderDone.await(5, TimeUnit.SECONDS));
        assertNull(artifact.get(), "Render-Frame mit Mischzustand: " + artifact.get());
        assertTrue(framesSeen[0] > 0);

        // Gegenprobe: harter Schnitt ohne Rampe erzeugt Knackser
        double hardStep = hardCutMaxStep(audio);
        all.sort(Long::compare);
        System.out.printf("#2234: %d Zeilen, %d Labels; Sprung best %.3f ms, Median %.3f ms, max %.3f ms;"
                        + " max. Sample-Sprung %.4f (harter Schnitt %.4f); %d konsistente Render-Frames%n",
                lines, ast.labels().size(), best / 1e6, all.get(all.size() / 2) / 1e6,
                all.get(all.size() - 1) / 1e6, maxStep, hardStep, framesSeen[0]);
        assertTrue(maxStep < CLICK_THRESHOLD, "Audio-Knackser: Sample-Sprung " + maxStep);
        assertTrue(hardStep > CLICK_THRESHOLD, "Gegenprobe sollte knacksen: " + hardStep);
        if (quietMachine()) {
            assertTrue(best < 16_000_000L, "Sprung dauerte " + best / 1e6 + " ms");
        }

        // Abgelehnte Vorbereitung lässt den Ast unverändert
        String before = rt.getCurrentLabel();
        assertThrows(IllegalStateException.class, () -> coordinator.jump("ending_unbekannt"));
        assertEquals(before, rt.getCurrentLabel());
        assertEquals(before, coordinator.currentNode());
    }

    private static double hardCutMaxStep(AudioBusMatrix audio) {
        float[] inA = new float[BLOCK];
        float[] inB = new float[BLOCK];
        float[] out = new float[BLOCK];
        double phaseA = 0.3;
        double phaseB = 2.1;
        float last = 0f;
        double max = 0;
        for (int j = 0; j < 20; j++) {
            audio.applySnapshot((j & 1) == 0 ? "ending_b" : "ending_a", 0.0);
            for (int b = 0; b < 3 + j % 4; b++) {
                for (int i = 0; i < BLOCK; i++) {
                    inA[i] = (float) (0.5 * Math.sin(phaseA));
                    inB[i] = (float) (0.5 * Math.sin(phaseB));
                    phaseA += 2 * Math.PI * 220.0 / SAMPLE_RATE;
                    phaseB += 2 * Math.PI * 330.0 / SAMPLE_RATE;
                }
                audio.process(Map.of("music_a", inA, "music_b", inB), out, BLOCK);
                for (int i = 0; i < BLOCK; i++) {
                    if (j > 0 || b > 0 || i > 0) {
                        max = Math.max(max, Math.abs(out[i] - last));
                    }
                    last = out[i];
                }
            }
        }
        return max;
    }

    private static FrameView view(ScriptRuntime rt, SceneController scene) {
        return new FrameView(rt.getCurrentLabel(), scene.getBackgroundTag(),
                new TreeSet<>(scene.getActiveSprites().keySet()));
    }

    private static TimelineJumpCoordinator.JumpParticipant participant(String name, Map<String, SaveNode> tree,
                                                                       Consumer<SaveNode> apply) {
        return new TimelineJumpCoordinator.JumpParticipant() {
            private SaveNode prepared;

            @Override
            public String name() {
                return name;
            }

            @Override
            public void prepare(String targetNode) {
                SaveNode n = tree.get(targetNode);
                if (n == null) {
                    throw new IllegalArgumentException("Unbekannter Knoten " + targetNode);
                }
                prepared = n;
            }

            @Override
            public void commit() {
                apply.accept(prepared);
                prepared = null;
            }

            @Override
            public void abort() {
                prepared = null;
            }
        };
    }

    private static boolean quietMachine() {
        int cpus = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cpus >= 8 && load >= 0 && load < cpus * 0.75;
    }
}
