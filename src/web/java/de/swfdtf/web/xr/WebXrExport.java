package de.swfdtf.web.xr;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** WebXR-Export ({@code #6065}): Testszene mit {@code immersive-vr}-Sitzung, stereoskopisch in WebGL 2. */
public final class WebXrExport {

    private WebXrExport() {
    }

    /**
     * Schreibt {@code index.html} und {@code xr.js}.
     *
     * @param dir Zielordner
     * @throws IOException bei Schreibfehlern
     */
    public static void export(Path dir) throws IOException {
        Files.createDirectories(dir);
        try (InputStream in = WebXrExport.class.getResourceAsStream("xr.js")) {
            Files.write(dir.resolve("xr.js"), Objects.requireNonNull(in, "xr.js").readAllBytes());
        }
        Files.writeString(dir.resolve("index.html"), "<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\">"
                + "<title>KAGAYAKI XR</title><style>html,body{margin:0;background:#000;color:#f5f5f7;"
                + "font:17px -apple-system,sans-serif}canvas{display:block;margin:auto}button{position:fixed;"
                + "left:50%;bottom:24px;transform:translateX(-50%);font:inherit;color:inherit;border:0;"
                + "border-radius:12px;padding:12px 20px;min-height:44px;background:#0a84ff}"
                + "button:disabled{background:#3a3a3c}button:focus-visible{outline:3px solid #fff}</style></head>"
                + "<body><canvas width=\"800\" height=\"450\"></canvas><button disabled>VR starten</button>"
                + "<script src=\"xr.js\"></script></body></html>", StandardCharsets.UTF_8);
    }
}
