package de.swfdtf.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Erkennung von Software-Renderern (llvmpipe, SwiftShader, WARP) mit einmaligem Hinweis ({@code #5588}).
 *
 * <p>Der vom Treiber gemeldete Renderer-Name wird gegen bekannte Software-Renderer geprüft. Ob der Hinweis
 * schon gezeigt wurde, merkt sich eine Markerdatei. Die Klasse öffnet keinen Dialog selbst: sie liefert die
 * Meldung über {@link #pendingMessage(String)}, und der Aufrufer bestätigt die Anzeige über
 * {@link #acknowledge()}. Nicht belegt: ein echter Start unter llvmpipe oder SwiftShader ist auf dem
 * Entwicklungsrechner (Apple M3, OpenGL 4.1) nicht möglich; die Verdrahtung in den Engine-Start fehlt noch.</p>
 */
public final class SoftwareRendererNotice {

    /** Mesa-Software-Renderer (Linux). */
    public static final String LLVMPIPE = "llvmpipe";

    /** Google-Software-Renderer (Chrome, Android-Emulator). */
    public static final String SWIFTSHADER = "SwiftShader";

    /** Microsoft-Software-Renderer (Windows). */
    public static final String WARP = "WARP";

    private static final List<String> KNOWN = List.of(LLVMPIPE, SWIFTSHADER, WARP);

    private final Path markerFile;

    /**
     * Erstellt die Prüfung mit einer Markerdatei für den einmaligen Hinweis.
     *
     * @param markerFile Datei, deren Vorhandensein bedeutet, dass der Hinweis bereits gezeigt wurde
     */
    public SoftwareRendererNotice(Path markerFile) {
        this.markerFile = Objects.requireNonNull(markerFile, "markerFile");
    }

    /**
     * Ordnet einen Renderer-Namen einem bekannten Software-Renderer zu.
     *
     * @param rendererName vom Treiber gemeldeter Renderer-Name, z. B. {@code llvmpipe (LLVM 17.0.6)}
     * @return kanonischer Name des Software-Renderers oder leer bei Hardware-Renderern
     */
    public static Optional<String> classify(String rendererName) {
        Objects.requireNonNull(rendererName, "rendererName");
        String lower = rendererName.toLowerCase(Locale.ROOT);
        return KNOWN.stream()
                .filter(known -> lower.contains(known.toLowerCase(Locale.ROOT)))
                .findFirst();
    }

    /**
     * Liefert die Hinweismeldung, falls der Renderer ein Software-Renderer ist und der Hinweis noch fehlt.
     *
     * @param rendererName vom Treiber gemeldeter Renderer-Name
     * @return Meldungstext oder leer
     */
    public Optional<String> pendingMessage(String rendererName) {
        Optional<String> kind = classify(rendererName);
        if (kind.isEmpty() || Files.exists(markerFile)) {
            return Optional.empty();
        }
        return Optional.of("Der Grafiktreiber läuft im Software-Modus (" + kind.get()
                + "). Die Leistung ist eingeschränkt.");
    }

    /**
     * Merkt sich, dass der Hinweis gezeigt wurde, damit er beim nächsten Start entfällt.
     *
     * @throws UncheckedIOException wenn die Markerdatei nicht geschrieben werden kann
     */
    public void acknowledge() {
        try {
            Path parent = markerFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(markerFile, "shown\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Markerdatei für Software-Renderer-Hinweis nicht schreibbar", e);
        }
    }
}
