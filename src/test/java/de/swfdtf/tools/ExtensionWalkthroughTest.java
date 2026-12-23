package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5378}: Der Rundgang nennt nur Befehle, die im Repository existieren, sodass er ohne externe
 * Doku von Projektanlage über Ausführen bis Debuggen durchlaufbar ist. Ein Mensch hat ihn nicht durchgespielt.
 */
class ExtensionWalkthroughTest {

    private static final Pattern GRADLE_TASK =
            Pattern.compile("tasks\\.register\\('([A-Za-z0-9]+)'|^task ([A-Za-z0-9]+)", Pattern.MULTILINE);

    @Test
    void everyStepHasTitleInstructionAndCommand() {
        for (ExtensionWalkthrough.Step step : ExtensionWalkthrough.steps()) {
            assertFalse(step.title().isBlank(), step.id());
            assertFalse(step.instruction().isBlank(), step.id());
            assertTrue(step.command().startsWith("./gradlew ") || step.command().startsWith("--"), step.id());
        }
    }

    @Test
    void walkthroughCoversCreateRunAndDebugSteps() {
        List<String> ids = ExtensionWalkthrough.steps().stream().map(ExtensionWalkthrough.Step::id).toList();

        assertEquals(List.of("projekt", "ausfuehren", "pruefen", "debuggen"), ids);
    }

    @Test
    void everyCommandExistsInBuildGradle() throws IOException {
        Set<String> tasks = gradleTasks(Path.of("build.gradle"));

        assertTrue(ExtensionWalkthrough.unresolvedCommands(tasks, Set.of()).isEmpty(),
                () -> "Rundgang nicht durchlaufbar: " + ExtensionWalkthrough.unresolvedCommands(tasks, Set.of()));
    }

    @Test
    void unknownTaskIsReported() {
        List<String> problems = ExtensionWalkthrough.unresolvedCommands(Set.of("runStudio"), Set.of());

        assertTrue(problems.stream().anyMatch(p -> p.contains("runStandalone")), problems::toString);
    }

    private static Set<String> gradleTasks(Path buildFile) throws IOException {
        Set<String> tasks = new HashSet<>();
        Matcher matcher = GRADLE_TASK.matcher(Files.readString(buildFile));
        while (matcher.find()) {
            tasks.add(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
        }
        return tasks;
    }
}
