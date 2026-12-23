package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Studio-Signale {@code #1363}. */
class StudioCueServiceTest {

    @Test
    void breakpointHitWithAudioOffTriggersOnlyTheConfiguredVisualCue(@TempDir Path project) throws IOException {
        List<StudioCueService.Event> sounds = new ArrayList<>();
        StudioCueService cues = new StudioCueService(sounds::add);
        StudioCueService.VisualCue custom = new StudioCueService.VisualCue("#ff00ff", 0.5);
        cues.configure(StudioCueService.Event.BREAKPOINT_HIT, custom);
        cues.setAudioEnabled(false);
        ScriptDebugger debugger = new ScriptDebugger();
        cues.attach(debugger);
        Files.writeString(project.resolve("t.vjava"), "label start:\n    \"eins\"\n    \"zwei\"\n");
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(project));
        debugger.attach(runtime);
        debugger.addBreakpoint("start", 1);
        runtime.start();
        runtime.advance();

        assertEquals(custom, cues.activeCue());
        assertEquals(List.of(), sounds);

        cues.overlay().layout(new Rect2f(0, 0, 100, 100));
        cues.overlay().update(0.6);
        assertNull(cues.activeCue());
        cues.setAudioEnabled(true);
        cues.signal(StudioCueService.Event.LINT_ERROR);
        assertEquals(List.of(StudioCueService.Event.LINT_ERROR), sounds);
    }
}
