package de.swfdtf.web.harness;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Kleine Helfer für die HTML-Hülle der Web-Seiten ({@code #5435}). */
public final class WebPages {

    private WebPages() {
    }

    /**
     * Arbeitsordner einer Testseite unterhalb von {@code build/web}.
     *
     * @param name Ordnername
     * @return Pfad (wird nicht angelegt)
     */
    public static Path workDir(String name) {
        return Path.of(System.getProperty("kagayaki.webDir", "build/web"), name);
    }

    /**
     * Schreibt {@code index.html}, das das WASM-GC-Modul lädt und {@code main} startet.
     *
     * @param dir    Zielordner mit {@code <module>.wasm}
     * @param module Basisname des Moduls
     * @param title  Seitentitel (ohne HTML-Sonderzeichen)
     */
    public static void writeIndex(Path dir, String module, String title) {
        write(dir, module, title, """
                <script src="%MODULE%.wasm-runtime.js"></script>
                <script>
                  TeaVM.wasmGC.load("%MODULE%.wasm")
                    .then(function (teavm) { teavm.exports.main([]); })
                    .catch(function (error) {
                      document.body.dataset.error = String(error && error.stack || error);
                      console.error(error);
                    });
                </script>
                """);
    }

    /**
     * Wie {@link #writeIndex} für ein mit dem JavaScript-Backend gebautes {@code <module>.js}.
     *
     * @param dir    Zielordner
     * @param module Basisname des Skripts
     * @param title  Seitentitel (ohne HTML-Sonderzeichen)
     */
    public static void writeScriptIndex(Path dir, String module, String title) {
        write(dir, module, title, """
                <script src="%MODULE%.js"></script>
                <script>main([]);</script>
                """);
    }

    private static void write(Path dir, String module, String title, String scripts) {
        String html = """
                <!DOCTYPE html>
                <html lang="de">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
                <title>%TITLE%</title>
                <style>
                  html, body { margin: 0; height: 100%; background: #000; color: #f5f5f7;
                    font: 17px/1.5 -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; }
                  #app { max-width: 720px; margin: 0 auto; min-height: 100%; display: flex;
                    flex-direction: column; justify-content: flex-end; gap: 12px; box-sizing: border-box;
                    padding: max(24px, env(safe-area-inset-top), var(--kg-top, 0px))
                      max(24px, env(safe-area-inset-right), var(--kg-right, 0px))
                      max(24px, env(safe-area-inset-bottom), var(--kg-bottom, 0px))
                      max(24px, env(safe-area-inset-left), var(--kg-left, 0px)); }
                  button { font: inherit; color: inherit; background: rgba(255,255,255,.12); border: 0;
                    border-radius: 12px; padding: 12px 16px; min-height: 44px; cursor: pointer; }
                  button:hover { background: rgba(255,255,255,.2); }
                  button:disabled { opacity: .4; cursor: default; }
                  button:focus-visible { outline: 3px solid #0a84ff; }
                  .who { font-weight: 600; color: #a1a1a6; }
                </style>
                </head>
                <body>
                <main id="app" aria-live="polite"></main>
                %SCRIPTS%</body>
                </html>
                """.replace("%SCRIPTS%", scripts).replace("%TITLE%", title).replace("%MODULE%", module);
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("index.html"), html, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
