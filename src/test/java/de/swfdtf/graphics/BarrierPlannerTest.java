package de.swfdtf.graphics;

import de.swfdtf.graphics.BarrierPlanner.Command;
import de.swfdtf.graphics.BarrierPlanner.ImageBarrier;
import de.swfdtf.graphics.BarrierPlanner.Kind;
import de.swfdtf.graphics.BarrierPlanner.Layout;
import de.swfdtf.graphics.BarrierPlanner.Pass;
import de.swfdtf.graphics.BarrierPlanner.Plan;
import de.swfdtf.graphics.BarrierPlanner.Usage;
import de.swfdtf.graphics.BarrierPlanner.Use;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4634}: Ein Testgraph mit 30 Pässen erzeugt höchstens so viele Barrieren wie ein handoptimiertes
 * Referenzskript und null Sync-Validation-Fehler. Das Referenzskript steht als Tabelle (Image → Pässe, vor denen
 * ein Mensch eine Barriere setzt) im Test, wird mit {@code ALL_COMMANDS}-Masken zu einem {@link Plan} gebaut und
 * muss selbst durch dieselbe Prüfung laufen; jede einzelne Barriere des geplanten Plans ist zudem notwendig
 * (Entfernen erzeugt Validation-Fehler).
 */
class BarrierPlannerTest {

    private static Use u(String resource, Usage usage) {
        return new Use(resource, usage);
    }

    /** Frame mit 30 Pässen (Partikel, 4 Schatten-Kaskaden, G-Buffer, SSAO, Licht, Transparenz, Bloom, Post). */
    private static List<Pass> thirtyPassFrame() {
        List<Pass> p = new ArrayList<>();
        p.add(Pass.of("particleSim", u("particles", Usage.COMPUTE_STORAGE_WRITE)));
        for (int i = 0; i < 4; i++) {
            p.add(Pass.of("shadow" + i, u("sh" + i, Usage.DEPTH_WRITE)));
        }
        p.add(Pass.of("gbuffer", u("gA", Usage.COLOR_WRITE), u("gB", Usage.COLOR_WRITE),
                u("gC", Usage.COLOR_WRITE), u("depth", Usage.DEPTH_WRITE)));
        p.add(Pass.of("decal", u("gA", Usage.COLOR_WRITE)));
        p.add(Pass.of("ssao", u("depth", Usage.FRAGMENT_SAMPLE), u("gB", Usage.FRAGMENT_SAMPLE),
                u("ssaoRaw", Usage.COLOR_WRITE)));
        p.add(Pass.of("ssaoBlurH", u("ssaoRaw", Usage.FRAGMENT_SAMPLE), u("ssaoTmp", Usage.COLOR_WRITE)));
        p.add(Pass.of("ssaoBlurV", u("ssaoTmp", Usage.FRAGMENT_SAMPLE), u("ssaoBlur", Usage.COLOR_WRITE)));
        p.add(Pass.of("lighting", u("gA", Usage.FRAGMENT_SAMPLE), u("gB", Usage.FRAGMENT_SAMPLE),
                u("gC", Usage.FRAGMENT_SAMPLE), u("depth", Usage.FRAGMENT_SAMPLE), u("sh0", Usage.FRAGMENT_SAMPLE),
                u("sh1", Usage.FRAGMENT_SAMPLE), u("sh2", Usage.FRAGMENT_SAMPLE), u("sh3", Usage.FRAGMENT_SAMPLE),
                u("ssaoBlur", Usage.FRAGMENT_SAMPLE), u("hdr", Usage.COLOR_WRITE)));
        p.add(Pass.of("sky", u("hdr", Usage.COLOR_WRITE), u("depth", Usage.DEPTH_READ)));
        p.add(Pass.of("transparent", u("hdr", Usage.COLOR_WRITE), u("depth", Usage.DEPTH_READ),
                u("particles", Usage.FRAGMENT_STORAGE_READ)));
        p.add(Pass.of("fog", u("hdr", Usage.COLOR_WRITE), u("depth", Usage.FRAGMENT_SAMPLE)));
        p.add(Pass.of("luminance", u("hdr", Usage.COMPUTE_SAMPLE), u("lum", Usage.COMPUTE_STORAGE_WRITE)));
        p.add(Pass.of("bloomThreshold", u("hdr", Usage.FRAGMENT_SAMPLE), u("bloom0", Usage.COLOR_WRITE)));
        for (int i = 1; i <= 4; i++) {
            p.add(Pass.of("down" + i, u("bloom" + (i - 1), Usage.FRAGMENT_SAMPLE),
                    u("bloom" + i, Usage.COLOR_WRITE)));
        }
        p.add(Pass.of("up3", u("bloom4", Usage.FRAGMENT_SAMPLE), u("bloom3", Usage.FRAGMENT_SAMPLE),
                u("up3", Usage.COLOR_WRITE)));
        p.add(Pass.of("up2", u("up3", Usage.FRAGMENT_SAMPLE), u("bloom2", Usage.FRAGMENT_SAMPLE),
                u("up2", Usage.COLOR_WRITE)));
        p.add(Pass.of("up1", u("up2", Usage.FRAGMENT_SAMPLE), u("bloom1", Usage.FRAGMENT_SAMPLE),
                u("up1", Usage.COLOR_WRITE)));
        p.add(Pass.of("up0", u("up1", Usage.FRAGMENT_SAMPLE), u("bloom0", Usage.FRAGMENT_SAMPLE),
                u("up0", Usage.COLOR_WRITE)));
        p.add(Pass.of("tonemap", u("hdr", Usage.FRAGMENT_SAMPLE), u("up0", Usage.FRAGMENT_SAMPLE),
                u("lum", Usage.FRAGMENT_STORAGE_READ), u("ldr", Usage.COLOR_WRITE)));
        p.add(Pass.of("fxaa", u("ldr", Usage.FRAGMENT_SAMPLE), u("aa", Usage.COLOR_WRITE)));
        p.add(Pass.of("ui", u("aa", Usage.COLOR_WRITE)));
        p.add(Pass.of("debug", u("aa", Usage.COLOR_WRITE)));
        p.add(Pass.of("blit", u("aa", Usage.TRANSFER_READ), u("back", Usage.TRANSFER_WRITE)));
        p.add(Pass.of("overlay", u("back", Usage.COLOR_WRITE)));
        return p;
    }

    private static final Map<String, Usage> FINAL = Map.of("back", Usage.PRESENT);

    /** Handoptimiertes Referenzskript: je Image die Pass-Indizes, vor denen eine Barriere steht (30 = Ende). */
    private static Map<String, int[]> referenceTable() {
        Map<String, int[]> t = new LinkedHashMap<>();
        t.put("particles", new int[]{0, 12});
        for (int i = 0; i < 4; i++) {
            t.put("sh" + i, new int[]{1 + i, 10});
        }
        t.put("gA", new int[]{5, 6, 10});
        t.put("gB", new int[]{5, 7});
        t.put("gC", new int[]{5, 10});
        t.put("depth", new int[]{5, 7, 11, 13});
        t.put("ssaoRaw", new int[]{7, 8});
        t.put("ssaoTmp", new int[]{8, 9});
        t.put("ssaoBlur", new int[]{9, 10});
        t.put("hdr", new int[]{10, 11, 12, 13, 14});
        t.put("lum", new int[]{14, 24});
        for (int i = 0; i < 5; i++) {
            t.put("bloom" + i, new int[]{15 + i, 16 + i});
        }
        String[] ups = {"up3", "up2", "up1", "up0"};
        for (int i = 0; i < 4; i++) {
            t.put(ups[i], new int[]{20 + i, 21 + i});
        }
        t.put("ldr", new int[]{24, 25});
        t.put("aa", new int[]{25, 26, 27, 28});
        t.put("back", new int[]{28, 29, 30});
        return t;
    }

    /** Baut aus der Tabelle einen Plan mit {@code ALL_COMMANDS}-Barrieren (wie ein Mensch es schreibt). */
    private static Plan referencePlan(List<Pass> passes) {
        Map<Integer, List<ImageBarrier>> byPass = new TreeMap<>();
        referenceTable().forEach((resource, positions) -> {
            Layout previous = Layout.UNDEFINED;
            for (int pos : positions) {
                Usage next = usageAt(passes, resource, pos);
                byPass.computeIfAbsent(pos, k -> new ArrayList<>()).add(new ImageBarrier(resource,
                        BarrierPlanner.STAGE_ALL_COMMANDS, -1L, BarrierPlanner.STAGE_ALL_COMMANDS, -1L, previous,
                        next.layout()));
                previous = next.layout();
            }
        });
        List<Command> commands = new ArrayList<>();
        byPass.forEach((pos, barriers) -> commands.add(new Command(Kind.PIPELINE_BARRIER, pos, -1, barriers)));
        return new Plan(commands);
    }

    private static Usage usageAt(List<Pass> passes, String resource, int pos) {
        if (pos == passes.size()) {
            return FINAL.get(resource);
        }
        return passes.get(pos).uses().stream().filter(x -> x.resource().equals(resource)).findFirst()
                .orElseThrow(() -> new AssertionError(resource + " wird in Pass " + pos + " nicht benutzt")).usage();
    }

    @Test
    void testGraphHasThirtyPasses() {
        assertEquals(30, thirtyPassFrame().size());
    }

    @Test
    void plannerNeverEmitsMoreBarriersThanTheHandOptimisedReferenceAndHasZeroValidationErrors() {
        List<Pass> passes = thirtyPassFrame();
        Plan reference = referencePlan(passes);
        assertEquals(61, reference.barrierCount(), "Handzählung der Referenztabelle");
        assertEquals(List.of(), BarrierPlanner.validate(passes, FINAL, reference),
                "das Referenzskript muss selbst gültig sein");

        Plan plan = BarrierPlanner.plan(passes, FINAL);
        List<String> errors = BarrierPlanner.validate(passes, FINAL, plan);
        System.out.printf("[#4634] geplant %d Barrieren in %d Befehlen (%d Split) gegen Referenz %d; "
                + "Validation-Fehler: %d%n", plan.barrierCount(), plan.commandCount(), plan.splitCount(),
                reference.barrierCount(), errors.size());
        assertEquals(List.of(), errors);
        assertTrue(plan.barrierCount() <= reference.barrierCount(),
                plan.barrierCount() + " > " + reference.barrierCount());
    }

    @Test
    void plannedBarrierPositionsEqualTheReferenceTablePerImage() {
        List<Pass> passes = thirtyPassFrame();
        Plan plan = BarrierPlanner.plan(passes, FINAL);
        Map<String, TreeSet<Integer>> actual = new TreeMap<>();
        for (Command c : plan.commands()) {
            if (c.kind() == Kind.SET_EVENT) {
                continue;
            }
            for (ImageBarrier b : c.barriers()) {
                actual.computeIfAbsent(b.resource(), k -> new TreeSet<>()).add(c.beforePass());
            }
        }
        Map<String, TreeSet<Integer>> expected = new TreeMap<>();
        referenceTable().forEach((r, positions) -> {
            TreeSet<Integer> s = new TreeSet<>();
            for (int pos : positions) {
                s.add(pos);
            }
            expected.put(r, s);
        });
        assertEquals(expected, actual);
    }

    @Test
    void everyPlannedBarrierIsNecessary() {
        List<Pass> passes = thirtyPassFrame();
        Plan plan = BarrierPlanner.plan(passes, FINAL);
        int removed = 0;
        for (int ci = 0; ci < plan.commands().size(); ci++) {
            Command original = plan.commands().get(ci);
            if (original.kind() == Kind.WAIT_EVENTS) {
                continue;
            }
            for (int bi = 0; bi < original.barriers().size(); bi++) {
                Plan reduced = without(plan, ci, bi);
                assertFalse(BarrierPlanner.validate(passes, FINAL, reduced).isEmpty(),
                        "Barriere " + original.barriers().get(bi) + " vor Pass " + original.beforePass()
                                + " ist überflüssig");
                removed++;
            }
        }
        assertEquals(plan.barrierCount(), removed);
    }

    /** Entfernt die Barriere {@code bi} des Befehls {@code ci}; bei Split-Barrieren auch die passende Wait-Hälfte. */
    private static Plan without(Plan plan, int ci, int bi) {
        Command target = plan.commands().get(ci);
        ImageBarrier barrier = target.barriers().get(bi);
        List<Command> out = new ArrayList<>();
        for (int i = 0; i < plan.commands().size(); i++) {
            Command c = plan.commands().get(i);
            boolean sameBarrierSlot = i == ci || (target.kind() == Kind.SET_EVENT && c.kind() == Kind.WAIT_EVENTS
                    && c.event() == target.event());
            if (!sameBarrierSlot) {
                out.add(c);
                continue;
            }
            List<ImageBarrier> rest = new ArrayList<>(c.barriers());
            rest.remove(i == ci ? bi : rest.indexOf(barrier));
            if (!rest.isEmpty()) {
                out.add(new Command(c.kind(), c.beforePass(), c.event(), rest));
            }
        }
        return new Plan(out);
    }

    @Test
    void splitBarriersSpanAtLeastOneUnrelatedPassAndPairSetWithWait() {
        List<Pass> passes = thirtyPassFrame();
        Plan plan = BarrierPlanner.plan(passes, FINAL);
        assertTrue(plan.splitCount() > 0);
        Map<Integer, Integer> setAt = new TreeMap<>();
        for (Command c : plan.commands()) {
            if (c.kind() == Kind.SET_EVENT) {
                setAt.put(c.event(), c.beforePass());
            }
        }
        int waits = 0;
        for (Command c : plan.commands()) {
            if (c.kind() == Kind.WAIT_EVENTS) {
                waits++;
                int set = setAt.get(c.event());
                assertTrue(c.beforePass() > set, "Wait muss nach dem Set liegen (Event " + c.event() + ")");
            }
        }
        assertEquals(plan.splitCount(), waits);
        // sh0 wird in Pass 1 geschrieben und erst in Pass 10 gelesen: Set vor Pass 2, Wait vor Pass 10.
        boolean found = plan.commands().stream().anyMatch(c -> c.kind() == Kind.SET_EVENT && c.beforePass() == 2
                && c.barriers().stream().anyMatch(b -> b.resource().equals("sh0")
                && b.oldLayout() == Layout.DEPTH_ATTACHMENT && b.newLayout() == Layout.SHADER_READ_ONLY));
        assertTrue(found);
    }

    @Test
    void layoutTransitionsChainThroughTheFrame() {
        Plan plan = BarrierPlanner.plan(thirtyPassFrame(), FINAL);
        List<Layout> depth = new ArrayList<>();
        for (Command c : plan.commands()) {
            if (c.kind() == Kind.WAIT_EVENTS) {
                continue;
            }
            c.barriers().stream().filter(b -> b.resource().equals("depth")).forEach(b -> depth.add(b.newLayout()));
        }
        assertEquals(List.of(Layout.DEPTH_ATTACHMENT, Layout.SHADER_READ_ONLY, Layout.DEPTH_READ_ONLY,
                Layout.SHADER_READ_ONLY), depth);
        Command first = plan.commands().get(0);
        assertEquals(Layout.UNDEFINED, first.barriers().get(0).oldLayout());
        assertEquals(0L, first.barriers().get(0).srcStage(), "erste Nutzung: keine Quell-Stage");
    }

    @Test
    void validatorReportsMissingBarriersWrongLayoutsAndBrokenSplitBarriers() {
        List<Pass> passes = List.of(
                Pass.of("write", u("img", Usage.COLOR_WRITE)),
                Pass.of("read", u("img", Usage.FRAGMENT_SAMPLE)));
        List<String> none = BarrierPlanner.validate(passes, Map.of(), new Plan(List.of()));
        assertFalse(none.isEmpty());
        assertTrue(none.stream().anyMatch(e -> e.contains("Layout")), none.toString());

        // richtiges Layout, aber keine Abhängigkeit: RAW-Hazard
        Plan layoutOnly = new Plan(List.of(
                new Command(Kind.PIPELINE_BARRIER, 0, -1, List.of(new ImageBarrier("img", 0, 0,
                        BarrierPlanner.STAGE_COLOR_OUTPUT, 0x100, Layout.UNDEFINED, Layout.COLOR_ATTACHMENT))),
                new Command(Kind.PIPELINE_BARRIER, 1, -1, List.of(new ImageBarrier("img", 0, 0,
                        BarrierPlanner.STAGE_FRAGMENT_SHADER, 0x100000000L, Layout.COLOR_ATTACHMENT,
                        Layout.SHADER_READ_ONLY)))));
        List<String> raw = BarrierPlanner.validate(passes, Map.of(), layoutOnly);
        assertTrue(raw.stream().anyMatch(e -> e.contains("ohne Abhängigkeit")), raw.toString());

        // falsches oldLayout
        Plan wrongOld = new Plan(List.of(
                new Command(Kind.PIPELINE_BARRIER, 0, -1, List.of(new ImageBarrier("img", 0, 0,
                        BarrierPlanner.STAGE_COLOR_OUTPUT, 0x100, Layout.SHADER_READ_ONLY, Layout.COLOR_ATTACHMENT)))));
        assertTrue(BarrierPlanner.validate(passes.subList(0, 1), Map.of(), wrongOld).stream()
                .anyMatch(e -> e.contains("oldLayout")));

        // Wait ohne Set
        Plan orphanWait = new Plan(List.of(new Command(Kind.WAIT_EVENTS, 1, 7, List.of())));
        assertTrue(BarrierPlanner.validate(passes, Map.of(), orphanWait).stream()
                .anyMatch(e -> e.contains("ohne SET_EVENT")));
    }

    @Test
    void sameLayoutReadAfterReadNeedsNoBarrierAndWriteAfterReadWaitsForAllReaders() {
        List<Pass> passes = List.of(
                Pass.of("w", u("a", Usage.COLOR_WRITE)),
                Pass.of("r1", u("a", Usage.FRAGMENT_SAMPLE)),
                Pass.of("r2", u("a", Usage.FRAGMENT_SAMPLE)),
                Pass.of("r3", u("a", Usage.COMPUTE_SAMPLE)),
                Pass.of("w2", u("a", Usage.COLOR_WRITE)));
        Plan plan = BarrierPlanner.plan(passes, Map.of());
        assertEquals(List.of(), BarrierPlanner.validate(passes, Map.of(), plan));
        // U->CA (w), CA->SRO (r1, deckt r2 und r3 ab), SRO->CA (w2)
        assertEquals(3, plan.barrierCount());
        ImageBarrier war = plan.commands().stream().filter(c -> c.beforePass() == 4)
                .flatMap(c -> c.barriers().stream()).findFirst().orElseThrow();
        assertEquals(BarrierPlanner.STAGE_COLOR_OUTPUT | BarrierPlanner.STAGE_FRAGMENT_SHADER
                | BarrierPlanner.STAGE_COMPUTE_SHADER, war.srcStage());
    }

    @Test
    void rejectsDuplicateUseOfOneImageInAPass() {
        List<Pass> passes = List.of(Pass.of("p", u("a", Usage.COLOR_WRITE), u("a", Usage.FRAGMENT_SAMPLE)));
        assertThrows(IllegalArgumentException.class, () -> BarrierPlanner.plan(passes, Map.of()));
    }
}
