package de.swfdtf.audio;

import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** {@code #2689}: Der Typewriter folgt den Wort-Zeitstempeln. */
class Chapter9ForcedAlignmentTest {

    private static final String[] VOCABULARY = {"Heute", "scheint", "die", "Sonne", "über", "dem", "Hof", "sehr"};

    @Test
    void wordProgressStaysWithin25MillisecondsOnTwentyCues(@TempDir Path dir) throws IOException {
        Random random = new Random(9);
        for (int cue = 0; cue < 20; cue++) {
            StringBuilder text = new StringBuilder();
            StringBuilder json = new StringBuilder("{\"word_segments\":[");
            List<Double> starts = new ArrayList<>();
            List<Integer> offsets = new ArrayList<>();
            double at = 0.1;
            for (int w = 0; w < 6; w++) {
                String word = VOCABULARY[random.nextInt(VOCABULARY.length)];
                offsets.add(text.length());
                text.append(word).append(w < 5 ? " " : ".");
                starts.add(at);
                json.append(String.format(Locale.ROOT, "%s{\"word\":\"%s\",\"start\":%.3f}", w > 0 ? "," : "",
                        word, at));
                at += 0.15 + random.nextDouble() * 0.6;
            }
            Path voice = dir.resolve("cue" + cue + ".ogg");
            Files.writeString(dir.resolve("cue" + cue + ".words.json"), json.append("]}"));

            var writer = new StyledTextLayout.TypewriterController(TextTagParser.parse(text.toString()), 40);
            writer.setCharTimes(ForcedAlignment.charTimes(text.toString(), ForcedAlignment.forVoice(voice)));
            double clock = 0;
            for (int w = 0; w < offsets.size(); w++) {
                while (writer.getVisibleCharCount() <= offsets.get(w)) {
                    writer.advance(1.0 / 60);
                    clock += 1.0 / 60;
                }
                assertEquals(starts.get(w), clock, 0.025, "Cue " + cue + ", Wort " + w);
            }
        }
    }

    @Test
    void readsTextGridAndMfaJsonAndRejectsForeignWords() {
        String grid = "item [1]:\n name = \"words\"\n intervals [1]:\n xmin = 0.0 \n xmax = 0.4 \n text = \"\" \n"
                + " intervals [2]:\n xmin = 0.4 \n xmax = 0.9 \n text = \"hallo\" \n item [2]:\n name = \"phones\"\n"
                + " intervals [1]:\n xmin = 0.4 \n xmax = 0.5 \n text = \"h\" \n";
        List<ForcedAlignment.Word> expected = List.of(new ForcedAlignment.Word("hallo", 0.4));
        assertEquals(expected, ForcedAlignment.parseTextGrid(grid));
        assertEquals(expected, ForcedAlignment.parseJson(
                "{\"tiers\":{\"words\":{\"entries\":[[0.4,0.9,\"hallo\"]]}}}"));
        assertArrayEquals(new double[] {0.4, 0.43, 0.46}, ForcedAlignment.charTimes("Hi!",
                List.of(new ForcedAlignment.Word("hi", 0.4))), 1e-9);
        assertNull(ForcedAlignment.charTimes("Tschüss", expected));
        // "İ" darf die Positionen nicht verschieben, "start": null nicht die ganze Datei verwerfen.
        assertEquals(6, ForcedAlignment.charTimes("İzmir!", List.of(new ForcedAlignment.Word("İzmir", 0.1))).length);
        assertEquals(expected, ForcedAlignment.parseJson("{\"word_segments\":[{\"word\":\"3\",\"start\":null},"
                + "{\"word\":\"hallo\",\"start\":0.4}]}"));
    }
}
