package de.swfdtf.tools;

import de.swfdtf.graphics.BarrierPlanner;
import de.swfdtf.graphics.BarrierPlanner.Command;
import de.swfdtf.graphics.BarrierPlanner.ImageBarrier;
import de.swfdtf.graphics.BarrierPlanner.Kind;
import de.swfdtf.graphics.BarrierPlanner.Layout;
import de.swfdtf.graphics.BarrierPlanner.Pass;
import de.swfdtf.graphics.BarrierPlanner.Plan;
import de.swfdtf.graphics.BarrierPlanner.Usage;
import de.swfdtf.graphics.BarrierPlanner.Use;
import de.swfdtf.tools.SyncHazardTimeline.DiagnosticKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4757}: {@link SyncHazardTimeline} visualisiert alle Barrieren eines Frames mit
 * Stage-Masks und meldet absichtlich doppelte sowie zu breite Barrieren zuverlässig.
 */
class SyncHazardTimelineTest {

    @Test
    void detectsIntentionalDuplicateBarrierAndOverlyBroadStageMask() {
        List<Pass> passes = List.of(
                Pass.of("gbuffer",
                        new Use("albedo", Usage.COLOR_WRITE),
                        new Use("depth", Usage.DEPTH_WRITE)),
                Pass.of("lighting",
                        new Use("albedo", Usage.FRAGMENT_SAMPLE),
                        new Use("depth", Usage.DEPTH_READ),
                        new Use("hdr", Usage.COLOR_WRITE)),
                Pass.of("post_fx",
                        new Use("hdr", Usage.FRAGMENT_SAMPLE),
                        new Use("swapchain", Usage.COLOR_WRITE))
        );

        // 1) Ein sauber geplanter Graph hat 0 überflüssige und 0 zu breite Barrieren.
        Plan cleanPlan = BarrierPlanner.plan(passes, Map.of());
        SyncHazardTimeline cleanTimeline = SyncHazardTimeline.analyze(passes, cleanPlan);
        assertEquals(0, cleanTimeline.redundantCount(), "Sauberer Plan darf keine doppelten Barrieren melden");
        assertEquals(0, cleanTimeline.overlyBroadCount());
        assertTrue(cleanTimeline.entries().size() >= 4);

        // 2) Absichtlich doppelte Barriere auf "albedo" direkt vor Pass 1 ("lighting") einfügen.
        List<Command> mutated = new ArrayList<>(cleanPlan.commands());
        ImageBarrier redundantAlbedo = new ImageBarrier(
                "albedo",
                BarrierPlanner.STAGE_COLOR_OUTPUT,
                Usage.COLOR_WRITE.access(),
                BarrierPlanner.STAGE_FRAGMENT_SHADER,
                Usage.FRAGMENT_SAMPLE.access(),
                Layout.SHADER_READ_ONLY,
                Layout.SHADER_READ_ONLY);
        int insertIndex = findInsertIndexBeforePass(mutated, 1);
        mutated.add(insertIndex, new Command(Kind.PIPELINE_BARRIER, 1, -1, List.of(redundantAlbedo)));

        // 3) Zusätzlich eine zu breite ALL_COMMANDS-Barriere vor Pass 2 ("post_fx") einfügen.
        ImageBarrier broadHdr = new ImageBarrier(
                "hdr",
                BarrierPlanner.STAGE_ALL_COMMANDS,
                Usage.COLOR_WRITE.access(),
                BarrierPlanner.STAGE_ALL_COMMANDS,
                Usage.FRAGMENT_SAMPLE.access(),
                Layout.SHADER_READ_ONLY,
                Layout.SHADER_READ_ONLY);
        mutated.add(new Command(Kind.PIPELINE_BARRIER, 2, -1, List.of(broadHdr)));

        SyncHazardTimeline timeline = SyncHazardTimeline.analyze(passes, new Plan(mutated));

        assertTrue(timeline.redundantCount() >= 1,
                "Absichtlich doppelte Barriere muss als überflüssig gemeldet werden");
        assertTrue(timeline.diagnostics().stream().anyMatch(
                d -> d.kind() == DiagnosticKind.REDUNDANT_DUPLICATE && "albedo".equals(d.resource())),
                "Diagnose muss doppelte Barriere für 'albedo' melden");
        assertEquals(1, timeline.overlyBroadCount());
        assertTrue(timeline.diagnostics().stream().anyMatch(
                d -> d.kind() == DiagnosticKind.OVERLY_BROAD_STAGE && "hdr".equals(d.resource())));

        String text = timeline.toTimelineText();
        assertTrue(text.contains("[REDUNDANT]"));
        assertTrue(text.contains("[BROAD]"));
        assertTrue(text.contains("ALL_COMMANDS"));
    }

    private static int findInsertIndexBeforePass(List<Command> commands, int passIndex) {
        int lastForPass = commands.size();
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).beforePass() == passIndex) {
                lastForPass = i + 1;
            }
        }
        return lastForPass;
    }
}
