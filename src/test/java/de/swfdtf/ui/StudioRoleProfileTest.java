package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Studio-Rollenprofile {@code #1333}. */
class StudioRoleProfileTest {

    @Test
    void writerHidesShaderAndProfilerAndRanksAuthoringFirst() {
        DockLayoutEngine dock = new DockLayoutEngine(new TabWellNode("main", java.util.List.of("story"), 0));
        dock.dock("shader", "main", DockLayoutEngine.DockSide.RIGHT);
        dock.dock("profiler", "main", DockLayoutEngine.DockSide.BOTTOM);
        DockWorkspace workspace = new DockWorkspace(dock);
        for (String id : new String[] {"story", "shader", "profiler"}) {
            workspace.register(id, id, new Fixed());
        }
        String full = dock.toJson();
        MultiModeCommandPalette palette = new MultiModeCommandPalette((file, line) -> { }, () -> 0L);
        for (String name : new String[] {"Attach Profiler", "Build Project", "New Story Label"}) {
            palette.addEntry(new MultiModeCommandPalette.Entry(MultiModeCommandPalette.Mode.COMMAND, name, null, 0,
                    () -> { }));
        }

        StudioRoleProfile.WRITER.apply(workspace, full, palette);
        workspace.layout(new Rect2f(0, 0, 1200, 800));
        palette.open(">");
        assertTrue(workspace.dock().wellOf("shader").isEmpty());
        assertTrue(workspace.dock().wellOf("profiler").isEmpty());
        assertTrue(workspace.dock().wellOf("story").isPresent());
        assertEquals("New Story Label", palette.results().get(0).name());
        assertFalse(StudioRoleProfile.WRITER.lintRules().isEmpty());

        StudioRoleProfile.ENGINEER.apply(workspace, full, palette);
        assertTrue(workspace.dock().wellOf("shader").isPresent());
        assertEquals("Build Project", palette.results().get(0).name());
    }
}
