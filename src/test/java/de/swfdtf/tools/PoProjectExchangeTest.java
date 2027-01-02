package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.tools.PoPotBridge.PoEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** {@code #2645}: {@code .vjava}-Projekt → PO → {@code msgfmt --check} → {@code .vjava} → PO. */
class PoProjectExchangeTest {

    private static final String SCRIPT = """
            default count = 2
            label start:
                "Wirklich?"
                "Du hast {count, plural, one {eine Münze} other {# Münzen}}."
                menu:
                    "Ja":
                        jump ende
            label ende:
                "Wirklich?"
                "Erste Zeile\\nzweite Zeile"
            """;

    @TempDir
    Path dir;

    @Test
    void roundTripPassesMsgfmtInFiveLanguages() throws IOException, InterruptedException {
        assumeTrue(msgfmtAvailable(), "msgfmt ist nicht installiert");
        Files.writeString(dir.resolve("main.vjava"), SCRIPT, StandardCharsets.UTF_8);
        for (String code : List.of("de", "en", "pl", "ru", "ar")) {
            List<PoEntry> template = PoProjectExchange.export(ProjectScanner.scan(dir), "ziel", code);
            assertEquals(5, template.size(), template.toString());
            assertEquals("start#1", template.get(0).msgctxt());
            List<PoEntry> filled = new ArrayList<>();
            for (PoEntry e : template) {
                List<String> forms = new ArrayList<>();
                for (int i = 0; i < e.msgstr().size(); i++) {
                    forms.add("T" + i + " " + e.msgid());
                }
                filled.add(new PoEntry(e.msgctxt(), e.msgid(), e.msgidPlural(), forms, e.translatorComment()));
            }
            String po = PoPotBridge.write(filled, code);
            Path file = dir.resolve(code + ".po");
            Files.writeString(file, po, StandardCharsets.UTF_8);
            Process msgfmt = new ProcessBuilder("msgfmt", "--check", "-o", dir.resolve(code + ".mo").toString(),
                    file.toString()).redirectErrorStream(true).start();
            String output = new String(msgfmt.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(0, msgfmt.waitFor(), output);

            Files.createDirectories(dir.resolve("tl"));
            Path tl = dir.resolve("tl/translations.vjava");
            Files.writeString(tl, PoProjectExchange.toVJava(PoPotBridge.parse(po), "ziel", code),
                    StandardCharsets.UTF_8);
            // Gleicher Quelltext in zwei Labels teilt sich in .vjava eine Übersetzung.
            List<PoEntry> back = PoProjectExchange.export(ProjectScanner.scan(dir), "ziel", code);
            assertEquals(filled.stream().map(PoEntry::msgstr).toList(), back.stream().map(PoEntry::msgstr).toList());
            Files.delete(tl);
        }
    }

    private static boolean msgfmtAvailable() {
        try {
            return new ProcessBuilder("msgfmt", "--version").redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
                    .waitFor(10, TimeUnit.SECONDS);
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
