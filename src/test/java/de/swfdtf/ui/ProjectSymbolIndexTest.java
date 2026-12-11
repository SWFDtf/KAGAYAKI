package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1249}: Go-to-Definition und Find-All-References. */
class ProjectSymbolIndexTest {

    /** Alle Formen, in denen der Parser ein Label als Ziel annimmt; {@code # REF} zählt die Sollstellen. */
    private static final List<String> FORMS = List.of(
            "    jump target # REF",
            "    call target # REF",
            "    call target(1, 2) # REF",
            "    menu:\n        \"A\" -> jump target # REF",
            "    menu:\n        \"B\" -> target # REF",
            "    menu:\n        \"C\" if flag -> jump target # REF",
            "    menu:\n        timeout 3 -> jump target # REF\n        \"D\":\n            return",
            "    menu:\n        timeout 3:\n            jump target # REF\n"
                    + "        \"E\":\n            call target # REF",
            "    if flag:\n        jump target # REF\n    else:\n        call target # REF",
            "    while flag:\n        call target # REF",
            "    after 2.0 jump target # REF\n    on_collide a b jump target # REF",
            "    on_event \"x\" call target # REF\n    on_overlap a b enter target # REF",
            "    trigger_zone z rect 0 0 5 5 call target # REF\n    on_interact a 5 jump target # REF",
            "    on_tween_end a jump target # REF\n    spawn_cutscene target # REF");

    private static final String DECOYS = String.join("\n",
            "    \"jump target\"",
            "    # jump target",
            "    // call target",
            "    jump target_extra",
            "    call screen target",
            "    anim_state hero idle a walk b jump target",
            "    jump expression target");

    private static Path write(Path dir, String name, String text) throws IOException {
        return Files.writeString(dir.resolve(name), text, StandardCharsets.UTF_8);
    }

    private static List<String> markedLines(Path dir) throws IOException {
        List<String> expected = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.sorted().toList()) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    if (lines.get(i).endsWith("# REF")) {
                        expected.add(file.getFileName() + ":" + (i + 1));
                    }
                }
            }
        }
        return expected;
    }

    /** Unabhängiges Orakel: Zielfelder aller AST-Records des echten Parsers. */
    private static void collectTargets(Object node, Map<String, Integer> counts) throws ReflectiveOperationException {
        if (node instanceof Iterable<?> many) {
            for (Object item : many) {
                collectTargets(item, counts);
            }
        } else if (node instanceof Map<?, ?> map) {
            collectTargets(map.values(), counts);
        } else if (node != null && node.getClass().isRecord()) {
            for (RecordComponent component : node.getClass().getRecordComponents()) {
                Object value = component.getAccessor().invoke(node);
                String name = component.getName();
                if (value instanceof String s && (name.equals("targetLabel") || name.equals("timeoutJumpLabel")
                        || name.equals("inlineJumpTarget"))) {
                    counts.merge(s, 1, Integer::sum);
                } else {
                    collectTargets(value, counts);
                }
            }
        }
    }

    @Test
    void findsEveryJumpCallAndMenuSiteAcrossTwelveFiles(@TempDir Path dir) throws Exception {
        Map<Integer, StringBuilder> files = new LinkedHashMap<>();
        for (int i = 0; i < FORMS.size(); i++) {
            files.computeIfAbsent(i % 12, k -> new StringBuilder())
                    .append("label part_").append(i).append(":\n").append(FORMS.get(i)).append('\n');
        }
        for (Map.Entry<Integer, StringBuilder> file : files.entrySet()) {
            write(dir, String.format("f%02d.vjava", file.getKey()), file.getValue().toString());
        }
        write(dir, "zz_def.vjava", "label target:\n    return\nlabel target_extra:\n" + DECOYS + "\n");

        ProjectSymbolIndex index = ProjectSymbolIndex.scan(dir);
        List<ProjectSymbolIndex.Occurrence> refs = index.references(ProjectSymbolIndex.Kind.LABEL, "target");
        List<String> found = refs.stream().map(o -> o.file().getFileName() + ":" + o.line()).toList();
        assertEquals(markedLines(dir), found);
        assertEquals(12, index.referencesByFile(ProjectSymbolIndex.Kind.LABEL, "target").size());

        Map<String, Integer> oracle = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            Path file = dir.resolve(String.format("f%02d.vjava", i));
            collectTargets(VJavaParser.parse(file).labels(), oracle);
        }
        assertEquals(oracle.get("target"), found.size(), "Parser und Index müssen übereinstimmen");
    }

    @Test
    void matchesTheParserOnTheWholeDemoProject() throws Exception {
        Path demo = Path.of("demo/project");
        Map<String, Integer> oracle = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(demo)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".vjava")).toList()) {
                collectTargets(VJavaParser.parse(file).labels(), oracle);
            }
        }
        assertFalse(oracle.isEmpty());
        ProjectSymbolIndex index = ProjectSymbolIndex.scan(demo);
        oracle.forEach((label, count) -> assertEquals(count.longValue(),
                index.references(ProjectSymbolIndex.Kind.LABEL, label).stream()
                        .filter(o -> !o.via().equals("action"))
                        .count(),
                label));
    }

    @Test
    void goToDefinitionByF12AndCtrlClickForAllKinds(@TempDir Path dir) throws IOException {
        write(dir, "defs.vjava", String.join("\n",
                "define e = Character(\"Eva\")",
                "image bg forest = \"bg/forest.png\"",
                "transform slide:",
                "    xpos 0",
                "screen hud():",
                "    textbutton \"x\" action \"jump:town\"",
                "label town:",
                "    return",
                ""));
        String use = String.join("\n",
                "label start:",
                "    e \"Hallo\"",
                "    scene bg forest",
                "    show e at slide",
                "    show screen hud",
                "    jump town",
                "    play music \"bg/forest.png\"",
                "");
        Path main = write(dir, "main.vjava", use);
        ProjectSymbolIndex index = ProjectSymbolIndex.scan(dir);
        List<String> jumps = new ArrayList<>();
        boolean[] ctrl = new boolean[1];
        FoldingCodeView view = new FoldingCodeView();
        view.layout(new Rect2f(0, 0, 600, 400));
        view.setDocument(main, use);
        view.setNavigation(index, (file, line) -> jumps.add(file.getFileName() + ":" + line), () -> ctrl[0]);

        int[][] positions = {{2, 4}, {3, 10}, {4, 15}, {5, 17}, {6, 9}, {7, 17}};
        for (int[] position : positions) {
            view.jumpTo(position[0], position[1]);
            assertTrue(view.dispatchKeyPressed(GLFW.GLFW_KEY_F12, 0));
        }
        assertEquals(List.of("defs.vjava:1", "defs.vjava:2", "defs.vjava:3", "defs.vjava:5", "defs.vjava:7",
                "defs.vjava:2"), jumps);

        jumps.clear();
        ctrl[0] = true;
        view.dispatchMouseDown(FoldingCodeView.GUTTER_WIDTH + 9 * FoldingCodeView.CELL_WIDTH + 1,
                5 * FoldingCodeView.LINE_HEIGHT + 1, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(List.of("defs.vjava:7"), jumps);

        view.jumpTo(6, 9);
        view.dispatchKeyPressed(GLFW.GLFW_KEY_F12, GLFW.GLFW_MOD_SHIFT);
        ReferenceListPanel panel = new ReferenceListPanel((file, line) -> jumps.add(file.getFileName() + ":" + line));
        panel.layout(new Rect2f(0, 0, 300, 300));
        panel.show(view.references());
        assertEquals(List.of("defs.vjava (1)", "  6: action", "main.vjava (1)", "  6: jump"), panel.rowTexts());
        jumps.clear();
        panel.dispatchMouseDown(5, 3 * ReferenceListPanel.ROW_HEIGHT + 1, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(List.of("main.vjava:6"), jumps);
    }
}
