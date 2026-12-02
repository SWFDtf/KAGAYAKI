package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4234}: Eine Referenz-{@code .ink.json} mit 30 Knots (Stitches, Gathers, Choices mit
 * Start-/Nur-Choice-Inhalt, Once-only, Bedingungen, bedingte Diverts, Tunnel, Glue, Tags, globale Variablen) wird
 * verlustfrei in ausführbare {@code .vjava}-Labels übersetzt und liefert beim Durchspielen exakt das erwartete
 * Transkript.
 */
class InkJsonTranspilerTest {

    /** Erzeugt die Referenz-Story im Ink-Runtime-Format (Version 21) samt erwartetem Transkript. */
    private static final class Reference {
        final StringBuilder knots = new StringBuilder();
        final List<String> expected = new ArrayList<>();
        final List<String> texts = new ArrayList<>();
        final List<String> knotNames = new ArrayList<>();
        final List<String> firstLine = new ArrayList<>();
        int gold;

        static String q(String s) {
            return "\"" + s + "\"";
        }

        static String text(String s) {
            return q("^" + s);
        }

        void knot(String name, String body) {
            if (knots.length() > 0) {
                knots.append(',');
            }
            knots.append(q(name)).append(':').append(body);
            knotNames.add(name);
        }

        String next(int i) {
            return i == 28 ? "{\"->\":\"k28\"}" : "{\"->\":\"k" + String.format("%02d", i + 1) + "\"}";
        }

        String say(String s) {
            texts.add(s);
            expected.add("S:" + s);
            return text(s) + ",\"\\n\"";
        }

        String choiceOnly(String label, String target, int flags) {
            texts.add(label);
            return "\"ev\",\"str\"," + text(label) + ",\"/str\",\"/ev\",{\"*\":\"" + target
                    + "\",\"flg\":" + flags + "}";
        }

        void build() {
            for (int i = 0; i < 29; i++) {
                String id = String.format("%02d", i);
                String name = "k" + id;
                String nxt = i == 28 ? "\"end\"" : "{\"->\":\"k" + String.format("%02d", i + 1) + "\"}";
                if (i == 28) {
                    firstLine.add("Knot 28: the end.");
                    knot(name, "[[" + say("Knot 28: the end.") + ",\"end\",null],{\"#f\":1}]");
                    continue;
                }
                if (i == 10) {
                    firstLine.add("Knot 10: a crossroads.");
                    knot(name, "[[" + say("Knot 10: a crossroads.") + ",{\"->\":\"k10.left\"},null],{\"left\":["
                            + say("You walk the left path.") + ",{\"->\":\"k10.right\"},{\"#f\":1}],\"right\":["
                            + say("You walk the right path.") + "," + nxt + ",{\"#f\":1}],\"#f\":1}]");
                    continue;
                }
                switch (i % 6) {
                    case 0 -> {
                        firstLine.add("Knot " + id + ": a quiet room.");
                        String w = say("Knot " + id + ": a quiet room.") + "," + choiceOnly("Go on " + id,
                                ".^.c-0", 20);
                        expected.add("M:Go on " + id);
                        knot(name, "[[" + w + ",{\"c-0\":[" + nxt + ",{\"#f\":5}],\"#f\":1}],null]");
                    }
                    case 1 -> {
                        firstLine.add("Knot " + id + ": the market.");
                        gold += 2;
                        String w = say("Knot " + id + ": the market.")
                                + ",\"ev\",{\"VAR?\":\"gold\"},2,\"+\",{\"VAR=\":\"gold\",\"re\":true},\"/ev\","
                                + choiceOnly("Walk on " + id, ".^.c-0", 4) + ",\"ev\",\"str\","
                                + text("Buy a charm " + id) + ",\"/str\",{\"VAR?\":\"gold\"},3,\">=\",\"/ev\","
                                + "{\"*\":\".^.c-1\",\"flg\":5}";
                        texts.add("Buy a charm " + id);
                        expected.add(gold >= 3 ? "M:Walk on " + id + "|Buy a charm " + id : "M:Walk on " + id);
                        knot(name, "[[" + w + ",{\"c-0\":[" + nxt + ",{\"#f\":5}],\"c-1\":[\"\\n\","
                                + text("You bought a charm.") + ",\"\\n\"," + nxt + ",{\"#f\":5}],\"#f\":1}],null]");
                        texts.add("You bought a charm.");
                    }
                    case 2 -> {
                        firstLine.add("Knot " + id + ": a locked door.");
                        String w = say("Knot " + id + ": a locked door.")
                                + ",[\"ev\",{\"^->\":\"" + name + ".0.2.$r1\"},{\"temp=\":\"$r\"},\"str\","
                                + "{\"->\":\".^.s\"},[{\"#n\":\"$r1\"}],\"/str\",\"/ev\","
                                + "{\"*\":\".^.^.c-0\",\"flg\":18},{\"s\":[" + text("Take the key") + ","
                                + "{\"->\":\"$r\",\"var\":true},null]}]";
                        texts.add("Take the key");
                        expected.add("M:Take the key");
                        expected.add("S:Take the key");
                        expected.add("S:You took the key.");
                        texts.add("You took the key.");
                        knot(name, "[[" + w + ",{\"c-0\":[\"ev\",{\"^->\":\"" + name + ".0.c-0.$r2\"},\"/ev\","
                                + "{\"temp=\":\"$r\"},{\"->\":\"" + name + ".0.2.s\"},[{\"#n\":\"$r2\"}],\"\\n\","
                                + text("You took the key.") + ",\"\\n\"," + nxt + ",{\"#f\":5}],\"#f\":1}],null]");
                    }
                    case 3 -> {
                        firstLine.add("Knot " + id + ": two doors.");
                        String w = say("Knot " + id + ": two doors.") + "," + choiceOnly("Left door " + id,
                                ".^.c-0", 4) + "," + choiceOnly("Right door " + id, ".^.c-1", 4);
                        expected.add("M:Left door " + id + "|Right door " + id);
                        expected.add("S:You went left.");
                        expected.add("S:They meet again.");
                        texts.addAll(List.of("You went left.", "You went right.", "They meet again."));
                        knot(name, "[[" + w + ",{\"c-0\":[\"\\n\"," + text("You went left.") + ",\"\\n\","
                                + "{\"->\":\".^.^.g-0\"},{\"#f\":5}],\"c-1\":[\"\\n\"," + text("You went right.")
                                + ",\"\\n\",{\"->\":\".^.^.g-0\"},{\"#f\":5}],\"g-0\":[" + text("They meet again.")
                                + ",\"\\n\"," + nxt + ",{\"#f\":5}],\"#f\":1}],null]");
                    }
                    case 4 -> {
                        firstLine.add("Knot " + id + ": counting coins.");
                        texts.addAll(List.of("Knot " + id + ": counting coins.", "Rich!", "Poor.",
                                "Done counting " + id + "."));
                        expected.add("S:Knot " + id + ": counting coins.");
                        expected.add(gold >= 3 ? "S:Rich!" : "S:Poor.");
                        expected.add("S:Done counting " + id + ".");
                        String w = text("Knot " + id + ": counting coins.") + ",\"\\n\",\"ev\",{\"VAR?\":\"gold\"},3,"
                                + "\">=\",\"/ev\",[{\"->\":\".^.b\",\"c\":true},{\"b\":[" + text("Rich!") + ",\"\\n\","
                                + "{\"->\":\"" + name + ".0.9\"},null]}],[{\"->\":\".^.b\"},{\"b\":[" + text("Poor.")
                                + ",\"\\n\",{\"->\":\"" + name + ".0.9\"},null]}],\"nop\","
                                + text("Done counting " + id + ".") + ",\"\\n\"," + nxt;
                        knot(name, "[[" + w + ",null],{\"#f\":1}]");
                    }
                    default -> {
                        firstLine.add("Knot " + id + ": the cave.");
                        String cave = say("Knot " + id + ": the cave.");
                        expected.add("S:Inside the tunnel.");
                        String w = cave + ",{\"->t->\":\"tunnel\"}," + say("Back from the tunnel.") + "," + nxt;
                        knot(name, "[[" + w + ",null],{\"#f\":1}]");
                    }
                }
            }
            texts.add("Inside the tunnel.");
            knot("tunnel", "[[" + text("Inside the tunnel.") + ",\"\\n\",\"->->\",null],{\"#f\":1}]");
        }

        String json() {
            build();
            String root = "[" + text("The story begins. ") + ",\"<>\",\"\\n\"," + text("Let us go.") + ",\"\\n\","
                    + "\"#\"," + text("intro") + ",\"/#\",{\"->\":\"k00\"},[\"done\",{\"#n\":\"g-0\"}],null]";
            String globals = "\"global decl\":[\"ev\",0,{\"VAR=\":\"gold\"},false,{\"VAR=\":\"met_guide\"},\"/ev\","
                    + "\"end\",null]";
            return "{\"inkVersion\":21,\"root\":[" + root + ",\"done\",{" + knots + "," + globals
                    + "}],\"listDefs\":{}}";
        }
    }

    private static List<String> play(VJavaAst.ProjectAst project) {
        ScriptRuntime runtime = new ScriptRuntime(project);
        runtime.start("start");
        List<String> transcript = new ArrayList<>();
        for (int guard = 0; guard < 500 && runtime.getStatus() != ScriptRuntime.Status.ENDED; guard++) {
            switch (runtime.getStatus()) {
                case WAITING_DIALOGUE -> {
                    transcript.add("S:" + runtime.getActiveDialogue().interpolatedText());
                    runtime.advance();
                }
                case WAITING_MENU -> {
                    List<ScriptRuntime.ChoiceOption> options = runtime.getActiveMenu().options();
                    List<String> shown = new ArrayList<>();
                    int first = -1;
                    for (int i = 0; i < options.size(); i++) {
                        if (options.get(i).visible()) {
                            shown.add(options.get(i).text());
                            if (first < 0 && options.get(i).enabled()) {
                                first = i;
                            }
                        }
                    }
                    transcript.add("M:" + String.join("|", shown));
                    runtime.choose(first);
                }
                default -> throw new AssertionError("unerwarteter Status " + runtime.getStatus());
            }
        }
        return transcript;
    }

    private static VJavaAst.ProjectAst project(Path dir, String vjava) throws IOException {
        Files.writeString(dir.resolve("story.vjava"), vjava, StandardCharsets.UTF_8);
        return ProjectScanner.scan(dir);
    }

    @Test
    void thirtyKnotReferenceStoryIsTranspiledLosslesslyIntoExecutableLabels(@TempDir Path dir) throws IOException {
        Reference ref = new Reference();
        String json = ref.json();

        InkJsonTranspiler.Result result = InkJsonTranspiler.transpile(json);

        assertEquals(30, result.knots(), "30 Knots");
        assertEquals(2, result.stitches());
        assertEquals(2, result.variables());
        assertEquals(List.of(), result.unsupported());
        assertTrue(result.vjava().contains("default gold = 0"), result.vjava());
        assertTrue(result.vjava().contains("label k10.left:"), result.vjava());

        VJavaAst.ProjectAst project = project(dir, result.vjava());
        for (String knot : ref.knotNames) {
            assertTrue(project.labels().containsKey(knot), "Label fehlt: " + knot);
        }
        assertTrue(project.labels().containsKey("k10.left") && project.labels().containsKey("k10.right"));
        assertEquals(new LinkedHashSet<>(result.labels()), project.labels().keySet(), "alle Labels parsebar");

        List<String> expected = new ArrayList<>();
        expected.add("S:The story begins. Let us go.");
        expected.addAll(ref.expected);
        assertEquals(expected, play(project));
    }

    @Test
    void everyInkTextAppearsInTheGeneratedScriptAndEveryKnotRunsStandalone(@TempDir Path dir) throws IOException {
        Reference ref = new Reference();
        String json = ref.json();
        InkJsonTranspiler.Result result = InkJsonTranspiler.transpile(json);

        Set<String> inkTexts = new LinkedHashSet<>();
        Matcher m = Pattern.compile("\"\\^([^\"]+)\"").matcher(json);
        while (m.find()) {
            inkTexts.add(m.group(1).strip());
        }
        for (String t : inkTexts) {
            assertTrue(result.vjava().contains(t), "Text verloren: " + t);
        }
        assertTrue(result.vjava().contains("// #intro"), "Tag bleibt als Kommentar erhalten");

        VJavaAst.ProjectAst project = project(dir, result.vjava());
        for (int i = 0; i < ref.knotNames.size() - 1; i++) {
            String knot = ref.knotNames.get(i);
            ScriptRuntime runtime = new ScriptRuntime(project);
            runtime.start(knot);
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus(), knot);
            assertEquals(ref.firstLine.get(i), runtime.getActiveDialogue().interpolatedText(), knot);
        }
    }

    @Test
    void onceOnlyChoicesDisappearAfterTheyWereChosen(@TempDir Path dir) throws IOException {
        String json = "{\"inkVersion\":21,\"root\":[[{\"->\":\"hub\"},[\"done\",{\"#n\":\"g-0\"}],null],\"done\","
                + "{\"hub\":[[\"^Hub.\",\"\\n\",\"ev\",\"str\",\"^Once\",\"/str\",\"/ev\","
                + "{\"*\":\".^.c-0\",\"flg\":20},\"ev\",\"str\",\"^Again\",\"/str\",\"/ev\","
                + "{\"*\":\".^.c-1\",\"flg\":4},{\"c-0\":[\"^Once used.\",\"\\n\",{\"->\":\"hub\"},{\"#f\":5}],"
                + "\"c-1\":[\"^Bye.\",\"\\n\",\"end\",{\"#f\":5}],\"#f\":1}],null]}],\"listDefs\":{}}";
        InkJsonTranspiler.Result result = InkJsonTranspiler.transpile(json);
        assertEquals(List.of(), result.unsupported());
        assertEquals(List.of("S:Hub.", "M:Once|Again", "S:Once used.", "S:Hub.", "M:Again", "S:Bye."),
                play(project(dir, result.vjava())));
    }

    @Test
    void unsupportedConstructsAreReportedInsteadOfDroppedSilently() {
        String json = "{\"inkVersion\":21,\"root\":[[\"^A\",\"\\n\",\"visit\",\"seq\",\"done\",null],\"done\",null],"
                + "\"listDefs\":{}}";
        InkJsonTranspiler.Result result = InkJsonTranspiler.transpile(json);
        assertEquals(2, result.unsupported().size(), result.unsupported().toString());
        assertTrue(result.unsupported().get(0).contains("visit"));
        assertFalse(result.vjava().isBlank());
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> InkJsonTranspiler.transpile("not json"));
        assertThrows(IllegalArgumentException.class, () -> InkJsonTranspiler.transpile("{\"root\":[]}"));
    }
}
