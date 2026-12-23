package de.swfdtf.web.studio;

import com.microsoft.playwright.Page;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * {@code #5621}: Der Prototyp öffnet einen Projektordner im Browser und zeigt Studio und Live-Game in getrennten
 * Tabs; Änderungen wirken im Live-Game.
 */
class WebStudioBrowserTest {

    private static final String SCRIPT = """
            define e = Character("Eva")

            label start:
                e "Hallo aus dem Studio"
                menu:
                    "Wohin?"
                    "Wald":
                        e "Im Wald"
                    "Turm":
                        e "Im Turm"
            """;

    @Test
    void studioOpensAProjectAndDrivesTheGameInASecondTab(@TempDir Path temp) throws IOException {
        Path project = Files.createDirectories(temp.resolve("probe"));
        Files.createDirectories(project.resolve("scripts"));
        Files.writeString(project.resolve("scripts/main.vjava"), SCRIPT);
        Path dir = WebPages.workDir("studio");
        TeaVmWebBuilder.build(WebStudioPage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "KAGAYAKI Studio");
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, studio) -> {
                studio.navigate(server.url("index.html"));
                studio.locator("#open").setInputFiles(project);
                studio.waitForFunction("() => !document.getElementById('live').disabled");
                Page game = studio.waitForPopup(() -> studio.click("#live"));
                game.locator("text=Hallo aus dem Studio").waitFor();
                studio.locator("text=Live-Game: Eva: Hallo aus dem Studio").waitFor();
                game.click("#next");
                game.click("text=Turm");
                game.locator("text=Im Turm").waitFor();
                studio.fill("#editor", SCRIPT.replace("Hallo aus dem Studio", "Geändert im Studio"));
                studio.click("#apply");
                game.locator("text=Geändert im Studio").waitFor();
                System.out.println("[#5621 " + engine + "] Tabs " + studio.context().pages().size()
                        + ", Studio: " + studio.textContent("#project"));
            });
        }
    }
}
