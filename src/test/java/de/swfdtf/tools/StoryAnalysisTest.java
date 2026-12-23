package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link StoryPathSampler} ({@code #5408}) und {@link SymbolicStoryExecutor} ({@code #5409}). */
class StoryAnalysisTest {

    private static final String STORY = """
            default mut = 0
            default schluessel = false

            label start:
                "Du stehst vor dem Haus."
                menu:
                    "Anklopfen":
                        $ mut = mut + 1
                    "Umrunden":
                        $ schluessel = true
                    "Warten":
                        pass
                jump tuer

            label tuer:
                menu:
                    "Aufschliessen" if schluessel:
                        jump keller
                    "Rufen":
                        $ mut = mut + 1
                    "Gehen":
                        jump heimweg
                if mut >= 2:
                    jump held
                "Niemand antwortet."
                jump nacht

            label keller:
                menu:
                    "Licht an":
                        jump schatz
                    "Im Dunkeln":
                        jump nacht

            label held:
                "Mutig!"
                return

            label heimweg:
                return

            label schatz:
                return

            label nacht:
                return

            label unerreichbar:
                return
            """;

    @TempDir
    Path dir;

    private VJavaAst.ProjectAst project(String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script);
        return ProjectScanner.scan(dir);
    }

    @Test
    void endDistributionConvergesWithinOnePercentAtTenThousandSamples() throws IOException {
        // Von Hand: Anklopfen/Warten (je 1/3, ohne Schlüssel) je 1/2 Rufen/Gehen; Umrunden je 1/3 von drei Optionen.
        double held = 1.0 / 6;
        double heimweg = 1.0 / 6 + 1.0 / 6 + 1.0 / 9;
        double nachtOhne = 1.0 / 6;
        double keller = 1.0 / 9;
        double nachtMit = 1.0 / 9;
        Map<String, Double> exact = Map.of("held", held, "heimweg", heimweg,
                "nacht", nachtOhne + nachtMit + keller / 2, "schatz", keller / 2);
        StoryPathSampler sampler = new StoryPathSampler(project(STORY), "start");
        for (long seed : new long[] {1, 2, 3}) {
            StoryPathSampler.Report report = sampler.sample(10_000, seed);
            assertEquals(exact.keySet(), report.endFrequencies().keySet());
            exact.forEach((end, p) -> assertEquals(p, report.endFrequencies().get(end), 0.01, end));
            assertEquals(0, report.unfinished());
            assertTrue(report.meanDecisions() > 2 && report.meanDecisions() < 3, "" + report.meanDecisions());
            assertTrue(report.meanSteps() > report.meanDecisions());
        }
    }

    @Test
    void producesAValidDecisionSequenceForEveryReachableEnding() throws IOException {
        SymbolicStoryExecutor executor = new SymbolicStoryExecutor(project(STORY), "start");
        SymbolicStoryExecutor.Exploration result = executor.explore();
        assertTrue(result.complete());
        assertEquals(Set.of("held", "heimweg", "schatz", "nacht"), result.endings().keySet());
        result.endings().forEach((end, witness) -> assertEquals(end, executor.endingOf(witness.decisions())));
        assertEquals(true, result.endings().get("schatz").flags().get("schluessel"));
    }

    @Test
    void choosesInputValuesFromConditionLiterals() throws IOException {
        SymbolicStoryExecutor executor = new SymbolicStoryExecutor(project("""
                label start:
                    input wort "Parole?"
                    if wort == "sesam":
                        jump offen
                    jump zu

                label offen:
                    return

                label zu:
                    return
                """), "start");
        SymbolicStoryExecutor.Exploration result = executor.explore();
        assertEquals(Set.of("offen", "zu"), result.endings().keySet());
        result.endings().forEach((end, witness) -> assertEquals(end, executor.endingOf(witness.decisions())));
    }
}
