package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.SceneLayer;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Prüf-Overlay für Übersetzungen ({@code #2698}, {@code Shift+F8}): Über jedem Textfeld stehen Fundstelle, Status,
 * Auslastung und Schrift. Ein Klick hinterlegt die Zeile, das Studio springt dorthin ({@link #JUMP_FILE}).
 */
public final class LqaInspectorOverlay extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "lqa_inspector";

    /** Sprungauftrag ans Studio, relativ zum Projekt: {@code Datei:Zeile}. */
    public static final String JUMP_FILE = ".kagayaki/studio-goto";

    /**
     * Ein geprüftes Textfeld.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     * @param file   Fundstelle relativ zum Projekt oder {@code null}
     * @param line   Zeile ab 1
     * @param status {@code übersetzt}, {@code fehlt} oder {@code Quelle}
     * @param fill   Textbreite in Prozent der Innenbreite
     * @param font   aktive Schrift
     */
    public record Hit(float x, float y, float width, float height, String file, int line, String status, int fill,
            String font) {

        /**
         * Beschriftung im Overlay.
         *
         * @return die Zeile über dem Feld
         */
        public String label() {
            return (file == null ? "ohne ID" : file + ":" + line) + " | " + status + " | " + fill + "% | " + font;
        }

        boolean contains(float px, float py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }
    }

    private final Path projectRoot;
    private final Fixed canvas = new Fixed() {
        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                jumpAt(lx, ly);
            }
            return true;
        }
    };
    private final List<Hit> hits = new ArrayList<>();

    /**
     * Overlay für ein Projekt.
     *
     * @param projectRoot Projektverzeichnis
     */
    public LqaInspectorOverlay(Path projectRoot) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR, true);
        this.projectRoot = projectRoot;
        setRoot(canvas);
    }

    /**
     * Liest alle sichtbaren Textfelder der übrigen Screens ein.
     *
     * @param screens  sichtbare Screens
     * @param language aktive Sprache
     * @param source   Ausgangssprache
     * @param fonts    Schriften
     */
    public void inspect(List<Screen> screens, String language, String source, FontManager fonts) {
        hits.clear();
        canvas.clearChildren();
        List<Path> files = scripts();
        for (Screen screen : screens) {
            if (screen != this && screen.getRoot() != null) {
                walk(screen.getRoot(), files, language, source, fonts);
            }
        }
        for (Hit hit : hits) {
            TextWidget label = new TextWidget(hit.label().replace("{", "{{").replace("[", "[["));
            label.setFontSize(13.0f);
            label.setColorHex(ThemePalette.ACTIVE_SELECTED);
            label.setDropShadow(true);
            canvas.addChildAt(label, hit.x(), Math.max(0.0f, hit.y() - 16.0f), 520.0f, 16.0f);
        }
    }

    /**
     * Ergebnis der letzten Prüfung.
     *
     * @return geprüfte Textfelder
     */
    public List<Hit> hits() {
        return List.copyOf(hits);
    }

    /**
     * Schreibt den Sprungauftrag für das Feld unter dem Punkt.
     *
     * @param x x
     * @param y y
     * @return {@code true}, wenn dort ein Feld mit Fundstelle liegt
     */
    public boolean jumpAt(float x, float y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (hit.file() != null && hit.contains(x, y)) {
                try {
                    Path target = projectRoot.resolve(JUMP_FILE);
                    Files.createDirectories(target.getParent());
                    Files.writeString(target, hit.file() + ":" + hit.line());
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                return true;
            }
        }
        return false;
    }

    private void walk(UiNode node, List<Path> files, String language, String source, FontManager fonts) {
        if (!node.isVisible()) {
            return;
        }
        String text = null;
        float size = 0.0f;
        if (node instanceof TextButton button) {
            text = button.getText();
            size = button.getFontSize();
        } else if (node instanceof TextWidget widget) {
            text = widget.getText();
            size = widget.getFontSize();
        }
        if (text != null && !text.isBlank()) {
            TextWidget probe = new TextWidget(text);
            probe.setFontSize(size);
            float inner = Math.max(1.0f, node.getContentBounds().width());
            float width = probe.measure(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY).x();
            hits.add(locate(node, files, text, language, source, Math.round(width * 100.0f / inner), fonts));
        }
        if (node instanceof TextButton) {
            return;
        }
        for (UiNode child : node.getChildren()) {
            walk(child, files, language, source, fonts);
        }
    }

    private Hit locate(UiNode node, List<Path> files, String text, String language, String source, int fill,
            FontManager fonts) {
        var b = node.getBounds();
        String font = fonts == null || fonts.getDefaultFontPath() == null ? "Standard" : fonts.getDefaultFontPath();
        boolean translated = !language.equals(source);
        String quoted = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        // Erst die Übersetzung in tl/<Sprache>/, sonst die Quellzeile außerhalb von tl/.
        for (boolean inTranslation : translated ? new boolean[] {true, false} : new boolean[] {false}) {
            for (Path file : files) {
                String relative = projectRoot.relativize(file).toString().replace('\\', '/');
                if (relative.startsWith("tl/") != inTranslation
                        || inTranslation && !relative.startsWith("tl/" + language + "/")) {
                    continue;
                }
                List<String> lines = read(file);
                for (int i = 0; i < lines.size(); i++) {
                    if (lines.get(i).contains(quoted)) {
                        return new Hit(b.x(), b.y(), b.width(), b.height(), relative, i + 1,
                                inTranslation ? "übersetzt" : translated ? "fehlt" : "Quelle", fill, font);
                    }
                }
            }
        }
        return new Hit(b.x(), b.y(), b.width(), b.height(), null, 0, translated ? "fehlt" : "Quelle", fill, font);
    }

    private List<Path> scripts() {
        try (Stream<Path> walk = Files.walk(projectRoot)) {
            return walk.filter(p -> p.getFileName().toString().endsWith(".vjava")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<String> read(Path file) {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
