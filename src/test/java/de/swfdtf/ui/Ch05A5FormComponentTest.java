package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst.ScreenDef;
import de.swfdtf.parser.VJavaAst.ScreenItem;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch05A5FormComponentTest {

    enum Quality { LOW, HIGH }

    record Audio(@UiRange(min = 0, max = 1) float volume, boolean muted) {
    }

    record Options(@UiLabel("Name") String name, @UiRange(min = 1, max = 10) int lives, Quality quality,
                   Audio audio) {
        Options {
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Name fehlt");
            }
        }
    }

    @Test
    void formWritesTypedChangesIntoNewRecordCopies() {
        Options start = new Options("Kai", 3, Quality.LOW, new Audio(0.5f, false));
        List<Options> seen = new ArrayList<>();
        RecordSchemaFormBuilder<Options> form = new RecordSchemaFormBuilder<>(start, seen::add);
        form.root().layout(new Rect2f(0, 0, 400, 800));
        ((ToggleSwitch) form.field("audio.muted")).toggle();
        ((Slider) form.field("lives")).setOnChanged(null);
        assertTrue(form.set("lives", "7"));
        assertTrue(form.set("quality", Quality.HIGH));
        TextInput name = (TextInput) form.field("name");
        name.setFocused(true);
        name.dispatchCharTyped('n');
        Options end = form.value();
        assertEquals(new Options("Kain", 7, Quality.HIGH, new Audio(0.5f, form.value().audio().muted())), end);
        assertNotSame(start, end);
        assertEquals(new Options("Kai", 3, Quality.LOW, new Audio(0.5f, false)), start);
        assertFalse(seen.isEmpty());
        assertFalse(form.set("lives", 99));
        assertFalse(form.set("lives", "abc"));
        assertFalse(form.set("name", ""));
        assertEquals("name: Name fehlt", form.error());
        assertEquals(end, form.value());
    }

    private static final String SOURCE = """
            @component Leaf(title):
                style "textbutton":
                    size 30
                textbutton "{title}" action="tap":
                slot "default":
                    text "leer":

            @component Third(title):
                on "tap" do="third:{title}" propagate=true:
                vbox:
                    component "Leaf" title="{title}-leaf":
                        textbutton "{title}" action="slot3":

            @component Second(title):
                on "tap" do="second:{title}" propagate=true:
                vbox:
                    component "Third" title="{title}-third":

            @component First(title):
                on "tap" do="first:{title}":
                vbox:
                    slot "header":
                    component "Second" title="{title}-second":

            screen main(title):
                vbox:
                    component "First" title="B":
                        fill "header":
                            textbutton "kopf {title}" action="head":
            """;

    private static List<ScreenItem> flatten(List<ScreenItem> items) {
        List<ScreenItem> out = new ArrayList<>();
        for (ScreenItem item : items) {
            out.add(item);
            out.addAll(flatten(item.children()));
        }
        return out;
    }

    private static List<TextButton> buttons(UiNode node) {
        List<TextButton> out = new ArrayList<>();
        if (node instanceof TextButton b) {
            out.add(b);
        }
        node.getChildren().forEach(c -> out.addAll(buttons(c)));
        return out;
    }

    @Test
    void fourNestedLevelsKeepBindingScopesAndEventBubbling() {
        ComponentSlotCompiler compiler = ComponentSlotCompiler.parse(Path.of("c.vjava"), SOURCE);
        ScreenDef def = compiler.expand("main");
        List<String> labels = flatten(def.items()).stream().filter(i -> "textbutton".equals(i.keyword()))
                .map(ScreenItem::primaryArg).toList();
        // Gleicher Parametername auf jeder Ebene; Slot-Inhalt sieht den Scope seines Aufrufers.
        assertEquals(List.of("kopf {title}", "B-second-third-leaf", "B-second-third"), labels);
        List<ScreenItem> own = flatten(def.items()).stream()
                .filter(i -> "textbutton".equals(i.keyword())).toList();
        assertEquals("30", own.get(1).properties().get("size"));
        assertFalse(own.get(2).properties().containsKey("size"), "Stil bleibt gekapselt");
        List<String> actions = new ArrayList<>();
        Screen screen = compiler.build("main", null, actions::add);
        List<TextButton> built = buttons(screen.getRoot());
        built.get(1).getOnClick().run();
        assertEquals(List.of("third:B-second-third", "second:B-second", "first:B"), actions);
        actions.clear();
        built.get(2).getOnClick().run();
        assertEquals(List.of("slot3"), actions);
        actions.clear();
        built.get(0).getOnClick().run();
        assertEquals(List.of("head"), actions);
    }

    @Test
    void stateBindingsAreRenamedPerScope() {
        String source = """
                @component Stat(value):
                    text "{value}":
                    bar:
                        value bind(value)

                @component Card(value):
                    component "Stat" value="{value}":

                screen main():
                    component "Card" value=$player.hp:
                """;
        List<ScreenItem> items = flatten(ComponentSlotCompiler.parse(Path.of("b.vjava"), source)
                .expand("main").items());
        assertEquals("[player.hp]", items.get(0).primaryArg());
        assertEquals("bind(player.hp)", items.get(1).properties().get("value"));
    }
}
