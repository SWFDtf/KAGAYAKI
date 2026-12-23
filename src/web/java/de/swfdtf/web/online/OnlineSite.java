package de.swfdtf.web.online;

import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.WebPages;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/** Stellt die Seiten dieses Pakets unter {@code build/web/} zusammen. */
final class OnlineSite {

    private OnlineSite() {
    }

    /** Playground, Live-Beispiele der Doku und Remote-Editor samt WebAssembly-Modul. */
    static Path playground() throws IOException {
        Path dir = WebPages.workDir("playground-site");
        TeaVmWebBuilder.build(PlaygroundMain.class, dir.resolve("playground"), "playground");
        for (String name : new String[] {"playground.html", "playground.js", "playground.css", "remote-editor.html"}) {
            try (InputStream in = OnlineSite.class.getResourceAsStream(name)) {
                Files.copy(Objects.requireNonNull(in, name), dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.copy(Path.of(System.getProperty("user.dir"), "docs", "live-beispiele.html"),
                dir.resolve("live-beispiele.html"), StandardCopyOption.REPLACE_EXISTING);
        return dir;
    }
}
