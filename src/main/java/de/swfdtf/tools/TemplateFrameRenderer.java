package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenAstBuilder;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Deterministischer Software-Renderer für die goldenen Vorlagen-Screenshots
 * ({@code #3050}, {@code TemplateVisualGoldenTest}). Rendert den <em>Startscreen</em> (Vorlagen-Screen
 * {@code template_main_menu}, sonst das eingebaute {@link MainMenuScreen}) und die
 * <em>erste Gameplay-Szene</em> (Hintergrund und Sprites des {@code SceneGraph} nach dem ersten Dialog, Dialogbox
 * bzw. Menü und HUD-Screens) in einen CPU-Framebuffer von {@value #WIDTH}×{@value #HEIGHT} Pixeln (Faktor 1/3 der
 * logischen 1920×1080).
 *
 * <p>Der Renderer arbeitet ausschließlich mit Ganzzahlarithmetik und Nearest-Neighbor-Sampling und braucht weder
 * OpenGL noch Schriftdateien: Text wird als deterministisches Pseudo-Glyphenraster aus dem Zeichencode gezeichnet
 * (Layout und Textänderungen bleiben sichtbar, die Glyphenform ist nicht die der echten Schrift). Echte
 * GPU-Screenshots decken die {@code gpuTest}-Goldens ab. 3D-Szenen erscheinen über ihren 2D-Hintergrund, nicht als
 * 3D-Geometrie.</p>
 */
public final class TemplateFrameRenderer {

    /** Framebuffer-Breite in Pixeln. */
    public static final int WIDTH = 640;
    /** Framebuffer-Höhe in Pixeln. */
    public static final int HEIGHT = 360;

    private static final float LOGICAL_W = 1920.0f;
    private static final float LOGICAL_H = 1080.0f;
    private static final float SCALE = WIDTH / LOGICAL_W;
    private static final int MAX_STEPS = 60;
    private static final String CLEAR_HEX = "#0d0e15";

    /**
     * Beide Screenshots einer Vorlage.
     *
     * @param startScreen    Startscreen
     * @param startSource    Herkunft ({@code template_main_menu} oder {@code builtin_main_menu})
     * @param gameplayScene  erste Gameplay-Szene
     * @param gameplayStatus Laufzeitstatus beim Einfrieren der Szene
     */
    public record Frames(PngImageCodec.Image startScreen, String startSource, PngImageCodec.Image gameplayScene,
                         String gameplayStatus) {
    }

    private final int[] pixels = new int[WIDTH * HEIGHT];
    private final Path projectRoot;
    private final Map<String, PngImageCodec.Image> imageCache = new HashMap<>();

    private TemplateFrameRenderer(Path projectRoot) {
        this.projectRoot = projectRoot;
        clear();
    }

    /**
     * Rendert Startscreen und erste Gameplay-Szene einer Vorlage.
     *
     * @param templateDir Projektwurzel einer erzeugten Vorlage
     * @return beide Bilder
     * @throws IOException bei Lesefehlern
     */
    public static Frames render(Path templateDir) throws IOException {
        Path root = Objects.requireNonNull(templateDir, "templateDir").toAbsolutePath().normalize();
        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build());
        engine.setProjectDescriptor(project.descriptor());
        engine.getLogger().setConsoleOutputEnabled(false);

        TemplateFrameRenderer start = new TemplateFrameRenderer(root);
        String source = start.drawStartScreen(project, engine);

        ScriptRuntime runtime = new ScriptRuntime(project, engine);
        runtime.setRandomSeed(3050L);
        runtime.start();
        for (int i = 0; i < MAX_STEPS && !firstSceneReached(runtime); i++) {
            stepRuntime(runtime);
        }
        TemplateFrameRenderer scene = new TemplateFrameRenderer(root);
        scene.drawGameplay(project, runtime);
        return new Frames(start.toImage(), source, scene.toImage(), runtime.getStatus().name());
    }

    /**
     * Rendert die Szene eines Labels bis zum ersten Dialog, Menü oder Skriptende ({@code #5293}).
     *
     * @param root    Projektwurzel
     * @param project gescanntes Projekt
     * @param label   Einstiegslabel
     * @return Bild
     * @throws IOException bei Lesefehlern
     */
    static PngImageCodec.Image renderLabel(Path root, VJavaAst.ProjectAst project, String label) throws IOException {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build());
        engine.setProjectDescriptor(project.descriptor());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(project, engine);
        runtime.setRandomSeed(3050L);
        runtime.start(label);
        for (int i = 0; i < MAX_STEPS && runtime.getStatus() != ScriptRuntime.Status.WAITING_DIALOGUE
                && runtime.getStatus() != ScriptRuntime.Status.WAITING_MENU
                && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
            stepRuntime(runtime);
        }
        TemplateFrameRenderer scene = new TemplateFrameRenderer(root);
        scene.drawGameplay(project, runtime);
        return scene.toImage();
    }

    private static boolean firstSceneReached(ScriptRuntime runtime) {
        ScriptRuntime.Status status = runtime.getStatus();
        boolean hasBackground = runtime.getSceneController().getBackgroundNode() != null;
        return status == ScriptRuntime.Status.ENDED || status == ScriptRuntime.Status.WAITING_MENU
                || (status == ScriptRuntime.Status.WAITING_DIALOGUE && hasBackground);
    }

    private static void stepRuntime(ScriptRuntime runtime) {
        switch (runtime.getStatus()) {
            case WAITING_DIALOGUE -> runtime.advance();
            case WAITING_INPUT -> {
                ScriptRuntime.InputPrompt input = runtime.getActiveInput();
                runtime.submitInput(input != null && input.defaultValue() != null && !input.defaultValue().isBlank()
                        ? input.defaultValue() : "Spieler");
            }
            default -> runtime.update(0.5);
        }
    }

    // ---- Szenen -------------------------------------------------------------------------------------------------

    private String drawStartScreen(VJavaAst.ProjectAst project, EngineAPI engine) throws IOException {
        VJavaAst.ScreenDef custom = project.screens().get("template_main_menu");
        Screen screen;
        String source;
        if (custom != null) {
            screen = ScreenAstBuilder.build(custom, null, action -> { });
            source = "template_main_menu";
        } else {
            screen = new MainMenuScreen(new ScriptSession(project, engine), new ScreenManager());
            source = "builtin_main_menu";
        }
        screen.layout(LOGICAL_W, LOGICAL_H);
        drawNode(screen.getRoot());
        return source;
    }

    private void drawGameplay(VJavaAst.ProjectAst project, ScriptRuntime runtime) throws IOException {
        SceneGraph graph = runtime.getSceneController().getSceneGraph();
        for (SceneLayer layer : graph.getLayersSorted()) {
            if (!layer.isVisible() || layer.getZOrder() >= SceneLayer.Z_SCREENS) {
                continue;
            }
            for (SceneNode node : layer.getSortedNodes()) {
                if (node instanceof SpriteNode sprite && sprite.isVisible() && sprite.getAssetPath() != null) {
                    drawSprite(sprite);
                }
            }
        }
        for (VJavaAst.ScreenDef def : new TreeMap<>(project.screens()).values()) {
            if (def.name().contains("hud")) {
                Screen hud = ScreenAstBuilder.build(def, runtime, action -> { });
                hud.layout(LOGICAL_W, LOGICAL_H);
                drawNode(hud.getRoot());
            }
        }
        ScriptRuntime.DialoguePrompt dialogue = runtime.getActiveDialogue();
        if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE && dialogue != null) {
            fillLogical(new Rect2f(160, 790, 1600, 250), "#0d0e15cc");
            strokeLogical(new Rect2f(160, 790, 1600, 250), "#388bfd", 4);
            if (dialogue.speakerName() != null) {
                text(dialogue.speakerName(), 200, 810, 30,
                        dialogue.speakerColorHex() != null ? dialogue.speakerColorHex() : "#58a6ff", 1500);
            }
            text(dialogue.interpolatedText(), 200, 870, 32, "#f0f6fc", 1520);
        }
        ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
        if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU && menu != null) {
            float y = 300;
            for (ScriptRuntime.ChoiceOption option : menu.options()) {
                if (!option.visible()) {
                    continue;
                }
                fillLogical(new Rect2f(560, y, 800, 80), option.enabled() ? "#161822ee" : "#161822aa");
                strokeLogical(new Rect2f(560, y, 800, 80), "#388bfd", 3);
                text(option.text(), 600, y + 22, 32, "#f0f6fc", 720);
                y += 110;
            }
        }
    }

    private void drawSprite(SpriteNode sprite) throws IOException {
        PngImageCodec.Image image = loadImage(sprite.getAssetPath());
        if (image == null) {
            return;
        }
        float w = sprite.getWidth() > 0 ? sprite.getWidth() : image.width();
        float h = sprite.getHeight() > 0 ? sprite.getHeight() : image.height();
        Rect2f bounds = sprite.getTransform().resolveBounds(w, h, LOGICAL_W, LOGICAL_H);
        blit(image, bounds, sprite.getTransform().getAlpha());
    }

    // ---- UI-Baum ------------------------------------------------------------------------------------------------

    private void drawNode(UiNode node) {
        if (node == null || !node.isVisible()) {
            return;
        }
        Rect2f bounds = node.getBounds();
        if (node.getBackgroundColorHex() != null) {
            fillLogical(bounds, node.getBackgroundColorHex());
        }
        if (node.getBorderColorHex() != null && node.getBorderThickness() > 0) {
            strokeLogical(bounds, node.getBorderColorHex(), node.getBorderThickness());
        }
        if (node instanceof TextButton button) {
            fillLogical(bounds, node.getBackgroundColorHex() != null ? node.getBackgroundColorHex()
                    : button.getCurrentSurfaceColorHex());
            text(button.getText(), bounds.x() + 12, bounds.y() + 8, button.getFontSize(), "#f0f6fc",
                    bounds.width() - 24);
        } else if (node instanceof TextWidget widget) {
            text(widget.getText(), bounds.x(), bounds.y(), widget.getFontSize(), widget.getColorHex(),
                    Math.max(bounds.width(), 1.0f));
        }
        for (UiNode child : new ArrayList<>(node.getChildren())) {
            drawNode(child);
        }
    }

    // ---- Primitive ----------------------------------------------------------------------------------------------

    private void clear() {
        Arrays.fill(pixels, parseColor(CLEAR_HEX));
    }

    private PngImageCodec.Image loadImage(String assetPath) throws IOException {
        if (imageCache.containsKey(assetPath)) {
            return imageCache.get(assetPath);
        }
        Path file = projectRoot.resolve(assetPath).normalize();
        PngImageCodec.Image image = null;
        if (file.startsWith(projectRoot) && file.toString().endsWith(".png")
                && Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            image = PngImageCodec.decode(Files.readAllBytes(file));
        }
        imageCache.put(assetPath, image);
        return image;
    }

    private void blit(PngImageCodec.Image image, Rect2f rect, float alpha) {
        int x0 = px(rect.x());
        int y0 = px(rect.y());
        int x1 = Math.max(x0 + 1, px(rect.right()));
        int y1 = Math.max(y0 + 1, px(rect.bottom()));
        int dw = x1 - x0;
        int dh = y1 - y0;
        int globalAlpha = Math.round(Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f);
        byte[] rgba = image.rgba();
        for (int y = Math.max(0, y0); y < Math.min(HEIGHT, y1); y++) {
            int sy = (int) (((2L * (y - y0) + 1) * image.height()) / (2L * dh));
            for (int x = Math.max(0, x0); x < Math.min(WIDTH, x1); x++) {
                int sx = (int) (((2L * (x - x0) + 1) * image.width()) / (2L * dw));
                int o = (sy * image.width() + sx) * 4;
                int a = ((rgba[o + 3] & 0xFF) * globalAlpha + 127) / 255;
                blend(x, y, rgba[o] & 0xFF, rgba[o + 1] & 0xFF, rgba[o + 2] & 0xFF, a);
            }
        }
    }

    private void fillLogical(Rect2f rect, String hex) {
        int argb = parseColor(hex);
        int a = argb >>> 24;
        int x0 = px(rect.x());
        int y0 = px(rect.y());
        int x1 = Math.max(x0 + 1, px(rect.right()));
        int y1 = Math.max(y0 + 1, px(rect.bottom()));
        fillPixels(x0, y0, x1, y1, (argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, a);
    }

    private void strokeLogical(Rect2f rect, String hex, float thickness) {
        int argb = parseColor(hex);
        int a = argb >>> 24;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int t = Math.max(1, px(thickness));
        int x0 = px(rect.x());
        int y0 = px(rect.y());
        int x1 = Math.max(x0 + 1, px(rect.right()));
        int y1 = Math.max(y0 + 1, px(rect.bottom()));
        fillPixels(x0, y0, x1, Math.min(y1, y0 + t), r, g, b, a);
        fillPixels(x0, Math.max(y0, y1 - t), x1, y1, r, g, b, a);
        fillPixels(x0, y0, Math.min(x1, x0 + t), y1, r, g, b, a);
        fillPixels(Math.max(x0, x1 - t), y0, x1, y1, r, g, b, a);
    }

    private void fillPixels(int x0, int y0, int x1, int y1, int r, int g, int b, int a) {
        for (int y = Math.max(0, y0); y < Math.min(HEIGHT, y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(WIDTH, x1); x++) {
                blend(x, y, r, g, b, a);
            }
        }
    }

    /** Pseudo-Glyphen: je Zeichen ein 5×7-Raster aus dem Zeichencode (deterministisch, keine Schriftdatei). */
    private void text(String value, float x, float y, float size, String hex, float maxWidth) {
        if (value == null) {
            return;
        }
        int argb = parseColor(hex);
        int a = argb >>> 24;
        float cell = size * 0.62f;
        float cw = size * 0.5f / 5.0f;
        float ch = size * 0.8f / 7.0f;
        float cursor = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c != ' ' && cursor + cell <= maxWidth) {
                long bits = glyphBits(c);
                for (int row = 0; row < 7; row++) {
                    for (int col = 0; col < 5; col++) {
                        if ((bits >> (row * 5 + col) & 1L) != 0) {
                            int gx0 = px(x + cursor + col * cw);
                            int gy0 = px(y + row * ch);
                            fillPixels(gx0, gy0, Math.max(gx0 + 1, px(x + cursor + (col + 1) * cw)),
                                    Math.max(gy0 + 1, px(y + (row + 1) * ch)), (argb >> 16) & 0xFF,
                                    (argb >> 8) & 0xFF, argb & 0xFF, a);
                        }
                    }
                }
            }
            cursor += cell;
        }
    }

    private static long glyphBits(char c) {
        long z = (c + 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z & 0x7_FFFF_FFFFL) | 0x4_0000_0000L;
    }

    private void blend(int x, int y, int r, int g, int b, int a) {
        if (a <= 0) {
            return;
        }
        int dst = pixels[y * WIDTH + x];
        int inv = 255 - a;
        int nr = (r * a + ((dst >> 16) & 0xFF) * inv + 127) / 255;
        int ng = (g * a + ((dst >> 8) & 0xFF) * inv + 127) / 255;
        int nb = (b * a + (dst & 0xFF) * inv + 127) / 255;
        pixels[y * WIDTH + x] = 0xFF000000 | nr << 16 | ng << 8 | nb;
    }

    private static int px(float logical) {
        return Math.round(logical * SCALE);
    }

    private static int parseColor(String hex) {
        String h = hex == null ? "#ffffff" : hex.trim();
        if (h.startsWith("#")) {
            h = h.substring(1);
        }
        try {
            if (h.length() == 3) {
                int v = Integer.parseInt(h, 16);
                int r = (v >> 8 & 0xF) * 17;
                int g = (v >> 4 & 0xF) * 17;
                int b = (v & 0xF) * 17;
                return 0xFF000000 | r << 16 | g << 8 | b;
            }
            if (h.length() == 6) {
                return 0xFF000000 | Integer.parseInt(h, 16);
            }
            if (h.length() == 8) {
                long v = Long.parseLong(h, 16);
                int a = (int) (v & 0xFF);
                return a << 24 | (int) (v >>> 8);
            }
        } catch (NumberFormatException ex) {
            // ungültige Farbe: Fallback weiß
        }
        return 0xFFFFFFFF;
    }

    private PngImageCodec.Image toImage() {
        byte[] rgba = new byte[WIDTH * HEIGHT * 4];
        for (int i = 0; i < pixels.length; i++) {
            rgba[i * 4] = (byte) (pixels[i] >> 16);
            rgba[i * 4 + 1] = (byte) (pixels[i] >> 8);
            rgba[i * 4 + 2] = (byte) pixels[i];
            rgba[i * 4 + 3] = (byte) 0xFF;
        }
        return new PngImageCodec.Image(WIDTH, HEIGHT, rgba);
    }
}
