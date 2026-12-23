package de.swfdtf.tools;

import de.swfdtf.ai.AiCapability;
import de.swfdtf.ai.AiProjectPolicy;
import de.swfdtf.ai.AiProvider;
import de.swfdtf.ai.AiProviderRegistry;
import de.swfdtf.ai.AiRequest;
import de.swfdtf.ai.AiResponse;
import de.swfdtf.ai.TranslationGlossary;
import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ContextualMtPipeline} ({@code #5413}) mit simuliertem Modell. */
class ContextualMtPipelineTest {

    @TempDir
    Path dir;

    private final List<AiRequest> requests = new ArrayList<>();

    private ContextualMtPipeline pipeline(Function<String, String> model) {
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        registry.register(new AiProvider() {
            @Override
            public String id() {
                return "test";
            }

            @Override
            public boolean remote() {
                return false;
            }

            @Override
            public Set<AiCapability> capabilities() {
                return Set.of(AiCapability.TEXT_GENERATION);
            }

            @Override
            public AiResponse generate(AiRequest request) {
                requests.add(request);
                return new AiResponse("test", "sim", "1", request.capability(), "text/plain",
                        model.apply(request.input()).getBytes(StandardCharsets.UTF_8));
            }
        });
        return new ContextualMtPipeline(registry, new TranslationGlossary(
                Map.of("Spiegel", "Mirror", "Zauberspiegel", "Magic Mirror", "Zwerg", "Dwarf")));
    }

    private List<ContextualMtPipeline.Line> run(Function<String, String> model) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                define eva = Character("Königin")

                label start:
                    eva "Spiegel, mein Zauberspiegel!"
                    "Der spiegel schweigt. [name] wartet."
                    menu:
                        "Fragen":
                            eva "Wo ist der Zwerg? Der Zwerg beim Spiegel?"
                    return
                """);
        return pipeline(model).translate(ProjectScanner.scan(dir), "en");
    }

    private static void assertGlossaryConsistent(List<ContextualMtPipeline.Line> lines) {
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).target().contains("Mirror") && lines.get(0).target().contains("Magic Mirror"));
        assertTrue(lines.get(1).target().contains("Mirror") && lines.get(1).target().contains("[name]"));
        assertEquals(2, lines.get(2).target().split("Dwarf", -1).length - 1);
        for (ContextualMtPipeline.Line line : lines) {
            assertTrue(!line.target().contains("Spiegel") && !line.target().contains("Zwerg")
                    && !line.target().contains("⟦"), line.target());
        }
    }

    @Test
    void translatesGlossaryTermsConsistentlyAndPassesCharacterContext() throws IOException {
        List<ContextualMtPipeline.Line> lines = run(input -> "EN " + input);
        assertGlossaryConsistent(lines);
        assertTrue(lines.stream().allMatch(l -> l.flags().isEmpty()), lines.toString());
        assertEquals("Königin", requests.get(0).parameters().get("speaker"));
        assertTrue(requests.get(1).parameters().get("context").contains("Königin: Spiegel"));
    }

    @Test
    void staysConsistentAndFlagsWhenTheModelMisbehaves() throws IOException {
        List<ContextualMtPipeline.Line> lines = run(input -> "looking glass");
        assertGlossaryConsistent(lines);
        assertTrue(lines.stream().allMatch(
                l -> l.flags().contains(ContextualMtPipeline.Flag.PLACEHOLDERS_LOST)));
        assertEquals(6, requests.size());
    }

    @Test
    void marksUnchangedAndModelReportedDoubts() throws IOException {
        assertTrue(run(input -> input).get(0).flags().contains(ContextualMtPipeline.Flag.UNCHANGED));
        assertTrue(run(input -> "EN " + input + " [?]").get(0).flags()
                .contains(ContextualMtPipeline.Flag.MODEL_UNSURE));
    }
}
