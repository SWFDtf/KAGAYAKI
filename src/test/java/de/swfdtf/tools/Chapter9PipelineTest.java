package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.IcuMessageFormatter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2730}, {@code #2739}, {@code #2788}, {@code #2796}. */
class Chapter9PipelineTest {

    @TempDir
    Path dir;

    @Test
    void fiftyLegacyPluralsBecomeWorkingIcu() throws IOException {
        String[][] words = {{"Münze(n)", "Münze", "Münzen"}, {"Brief(e)", "Brief", "Briefe"},
            {"Auto(s)", "Auto", "Autos"}, {"Kind/Kinder", "Kind", "Kinder"}, {"Apfel/Äpfel", "Apfel", "Äpfel"},
            {"file(s)", "file", "files"}, {"Uhr(en)", "Uhr", "Uhren"}, {"Bild(er)", "Bild", "Bilder"},
            {"child/children", "child", "children"}, {"box(es)", "box", "boxes"}};
        StringBuilder script = new StringBuilder("label start:\n");
        for (int i = 0; i < 50; i++) {
            script.append("    \"Fall ").append(i).append(": [n").append(i).append("] ").append(words[i % 10][0])
                    .append(" übrig, [name].\"\n");
        }
        Path file = dir.resolve("s.vjava");
        Files.writeString(file, script);

        assertEquals(50, IcuMigrationCli.migrate(dir, false).size());
        assertEquals(script.toString(), Files.readString(file));
        List<IcuMigrationCli.Change> changes = IcuMigrationCli.migrate(dir, true);

        for (int i = 0; i < 50; i++) {
            IcuMigrationCli.Change change = changes.get(i);
            String one = IcuMessageFormatter.format(change.after(), "english", name -> 1);
            String two = IcuMessageFormatter.format(change.after(), "english", name -> 2);
            assertEquals("1 " + words[i % 10][1], one);
            assertEquals("2 " + words[i % 10][2], two);
            assertEquals(change.one(), one);
            assertEquals(change.other(), two);
        }
        assertTrue(Files.readString(file).contains("[name]"));
        assertEquals(0, IcuMigrationCli.migrate(dir, false).size());
        ProjectScanner.scan(dir);
    }

    @Test
    void auditOfAHundredThousandStringsIsFastAndIncremental() throws IOException {
        for (int language = 0; language < 12; language++) {
            Path folder = Files.createDirectories(dir.resolve("tl/l" + language));
            for (int file = 0; file < 8; file++) {
                StringBuilder text = new StringBuilder("translate l" + language + " strings:\n");
                for (int i = 0; i < 1050; i++) {
                    text.append("    old \"Line ").append(i).append(" [name] {b}x{/b}\"\n    new \"Zeile ")
                            .append(i).append(" [name] {b}y{/b}\"\n");
                }
                Files.writeString(folder.resolve("f" + file + ".vjava"), text);
            }
        }
        ParallelLocAudit audit = new ParallelLocAudit();
        long start = System.nanoTime();
        assertEquals(List.of(), audit.audit(dir));
        long millis = (System.nanoTime() - start) / 1_000_000;

        assertTrue(millis < 800, "Audit über 100800 Strings: " + millis + " ms");
        assertEquals(96, audit.checkedFiles());
        Path changed = dir.resolve("tl/l3/f2.vjava");
        Files.writeString(changed, "translate l3 strings:\n    old \"Hi [name]\"\n    new \"Hallo\"\n"
                + "    old \"Bye\"\n    new \"\"\n");
        assertEquals(List.of(3, 5), audit.audit(dir).stream().map(ParallelLocAudit.Finding::line).toList());
        assertEquals(1, audit.checkedFiles());
    }

    @Test
    void readingHintsLeaveTheNameAndReachGlossaryAndXliff() throws IOException {
        Files.writeString(dir.resolve("s.vjava"), "define a = Character(\"Ælric{reading=ˈælrɪk}\")\n"
                + "define b = Character(\"Mio\", reading=\"みお\")\n\nlabel start:\n    a \"Hi.\"\n");
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);

        assertEquals("Ælric", project.characters().get("a").displayName());
        assertEquals("id,name,reading\na,Ælric,ˈælrɪk\nb,Mio,みお\n", SpeakerGlossary.csv(project));
        Xliff21Bridge bridge = new Xliff21Bridge();
        assertTrue(bridge.export(bridge.collectUnits(project), "de", "en").contains("Ælric = ˈælrɪk"));
    }

    @Test
    void sortingFollowsTheLanguage() {
        assertEquals(List.of("Apfel", "Ärger", "Zebra"),
                LocaleCollation.sort(new ArrayList<>(List.of("Ärger", "Zebra", "Apfel")), Locale.GERMANY));
        assertEquals(List.of("あめ", "アリ", "いぬ", "かさ", "がっこう", "きつね"),
                LocaleCollation.sort(List.of("きつね", "いぬ", "がっこう", "アリ", "かさ", "あめ"), Locale.JAPAN));
    }
}
