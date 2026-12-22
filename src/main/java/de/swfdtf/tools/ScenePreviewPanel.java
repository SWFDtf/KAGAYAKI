package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Engine-seitiger Teil der Szenen-Vorschau neben dem Skript ({@code #5293}): ordnet die Cursorzeile einem Label zu
 * und rendert dessen erste Szene als PNG ({@link TemplateFrameRenderer}: echte Bilder, Pseudo-Glyphen für Text).
 *
 * <p>Die VS-Code-Webview, die dieses PNG anzeigen soll, gibt es noch nicht. Nicht threadsicher.</p>
 */
public final class ScenePreviewPanel {

    /**
     * Neues Vorschaubild.
     *
     * @param label Label unter dem Cursor
     * @param png   gerenderte Szene als PNG
     */
    public record Preview(String label, byte[] png) {
    }

    private final Path projectRoot;
    private String currentLabel;

    /**
     * Erzeugt die Vorschau für ein Projekt.
     *
     * @param projectRoot Projektwurzel
     */
    public ScenePreviewPanel(Path projectRoot) {
        this.projectRoot = Objects.requireNonNull(projectRoot, "projectRoot").toAbsolutePath().normalize();
    }

    /**
     * Meldet eine Cursorbewegung. Gerendert wird nur, wenn der Cursor in ein anderes Label wechselt.
     *
     * @param script Skriptdatei
     * @param line   1-basierte Cursorzeile
     * @return neues Bild oder leer, wenn sich das Label nicht geändert hat oder über der Zeile keines beginnt
     * @throws IOException bei Lesefehlern
     */
    public Optional<Preview> onCursorMoved(Path script, int line) throws IOException {
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectRoot);
        Path file = script.toAbsolutePath().normalize();
        VJavaAst.LabelNode label = null;
        for (VJavaAst.LabelNode candidate : project.labels().values()) {
            if (candidate.lineNumber() <= line && sameFile(file, candidate.sourceFile())
                    && (label == null || candidate.lineNumber() > label.lineNumber())) {
                label = candidate;
            }
        }
        if (label == null || label.name().equals(currentLabel)) {
            return Optional.empty();
        }
        byte[] png = PngImageCodec.encode(TemplateFrameRenderer.renderLabel(projectRoot, project, label.name()));
        currentLabel = label.name();
        return Optional.of(new Preview(label.name(), png));
    }

    /** Verwirft das gemerkte Label, damit die nächste Cursorbewegung neu rendert (z. B. nach dem Speichern). */
    public void invalidate() {
        currentLabel = null;
    }

    private boolean sameFile(Path file, String sourceFile) {
        Path source = Path.of(sourceFile);
        return source.isAbsolute() ? file.equals(source.normalize()) : file.endsWith(source);
    }
}
