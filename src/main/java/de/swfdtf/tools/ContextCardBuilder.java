package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kontextbilder für Übersetzer ({@code #2732}): je Label ein JPEG mit Hintergrund, Dialogkasten und erster Zeile, im
 * XLIFF als {@code mda:metadata} an jeder Einheit verlinkt.
 */
public final class ContextCardBuilder {

    private static final int WIDTH = 384;
    private static final int HEIGHT = 216;

    private ContextCardBuilder() {
    }

    /**
     * Einstieg: {@code <Projekt> <Paketordner> <Quellsprache> <Zielsprache>}.
     *
     * @param args Argumente
     * @throws IOException wenn Lesen oder Schreiben scheitert
     */
    public static void main(String[] args) throws IOException {
        System.out.println(exportPackage(Path.of(args[0]), Path.of(args[1]), args[2], args[3]).size()
                + " Kontextbilder");
    }

    /**
     * Baut den Übersetzer-Ordner: {@code cards/<label>.jpg} und {@code <ziel>.xlf}.
     *
     * @param projectRoot    Projektverzeichnis
     * @param target         Paketordner
     * @param sourceLanguage Ausgangssprache
     * @param targetLanguage Zielsprache
     * @return Label und Bildpfad relativ zum Paket
     * @throws IOException wenn Lesen oder Schreiben scheitert
     */
    public static Map<String, String> exportPackage(Path projectRoot, Path target, String sourceLanguage,
            String targetLanguage) throws IOException {
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectRoot);
        Map<String, String> cards = new LinkedHashMap<>();
        Map<String, Integer> used = new LinkedHashMap<>();
        String background = "";
        try (FontAtlas font = FontAtlas.createBuiltinFallback(13.0f, false)) {
            for (VJavaAst.LabelNode label : project.labels().values()) {
                String own = firstScene(label.statements());
                background = own == null ? background : own;
                SoftCanvas canvas = card(projectRoot, project, background, label, font);
                String base = label.name().replaceAll("[^\\p{L}\\p{N}_.-]", "_");
                int twin = used.merge(base.toLowerCase(java.util.Locale.ROOT), 1, Integer::sum);
                String file = "cards/" + base + (twin > 1 ? "-" + twin : "") + ".jpg";
                canvas.writeJpeg(target.resolve(file));
                cards.put(label.name(), file);
            }
        }
        Xliff21Bridge bridge = new Xliff21Bridge();
        Files.createDirectories(target);
        Files.writeString(target.resolve(targetLanguage + ".xlf"),
                bridge.export(bridge.collectUnits(project), sourceLanguage, targetLanguage, cards),
                StandardCharsets.UTF_8);
        return cards;
    }

    private static SoftCanvas card(Path root, VJavaAst.ProjectAst project, String background,
            VJavaAst.LabelNode label, FontAtlas font) throws IOException {
        SoftCanvas canvas = new SoftCanvas(WIDTH, HEIGHT);
        canvas.fill(0, 0, WIDTH, HEIGHT, "#1b1d2b");
        VJavaAst.ImageDef image = project.images().get(background);
        String path = image != null ? image.assetPath() : background;
        if (!path.isEmpty() && !canvas.cover(root.resolve(path)) && path.startsWith("#")) {
            canvas.fill(0, 0, WIDTH, HEIGHT, path);
        }
        canvas.fill(8, HEIGHT - 72, WIDTH - 16, 64, "#000000c0");
        VJavaAst.SayStatement say = label.statements().stream()
                .filter(VJavaAst.SayStatement.class::isInstance).map(VJavaAst.SayStatement.class::cast)
                .findFirst().orElse(null);
        canvas.text(font, label.name(), 16, HEIGHT - 52, "#ffd166");
        if (say != null) {
            String line = say.text().replaceAll("\\{[^}]*}", "");
            while (line.length() > 1 && font.measureTextWidth(line, font.getBaseSize(), 0) > WIDTH - 32) {
                line = line.substring(0, line.length() - 1);
            }
            canvas.text(font, line, 16, HEIGHT - 30, "#ffffff");
        }
        return canvas;
    }

    private static String firstScene(List<VJavaAst.Statement> statements) {
        for (VJavaAst.Statement statement : statements) {
            if (statement instanceof VJavaAst.SceneStatement scene) {
                return scene.bgTag();
            }
        }
        return null;
    }
}
