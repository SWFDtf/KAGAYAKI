package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Schrift-Paarungen und Kontrast im Studio ({@code #2774}, {@code Shift+K}): Titel-, Oberflächen- und Dialogschrift
 * gleichzeitig vor den Textbox-Hintergründen, mit WCAG-Stufe.
 */
public final class FontPairingTester extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "font_pairing";

    private static final String[][] BACKGROUNDS = {
        {"Textbox", ThemePalette.PANEL_SURFACE}, {"Erhaben", ThemePalette.ELEVATED},
        {"Hell", "#e8e8f0"}, {"Mittelgrau", "#777a88"}
    };

    /** WCAG-Stufe. */
    public enum Level {
        /** Nicht erreicht. */
        FAIL,
        /** AA. */
        AA,
        /** AAA. */
        AAA
    }

    private final List<String> fonts = new ArrayList<>();
    private final TextWidget display = new TextWidget("");
    private final TextWidget interfaceText = new TextWidget("");
    private final TextWidget dialogue = new TextWidget("");
    private final TextWidget badge = new TextWidget("");
    private final Frame box = new Frame();
    private final Slider size = new Slider(22.0f, 12.0f, 48.0f, value -> refresh());
    private final Slider shadow = new Slider(0.0f, 0.0f, 1.0f, value -> refresh());
    private int pairing;
    private int background;

    /**
     * Erzeugt den Tester.
     *
     * @param projectDir Projektwurzel; Schriften unter {@code assets/fonts} und {@code fonts} bilden die Paarungen
     */
    public FontPairingTester(Path projectDir) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR, true);
        fonts.add("");
        for (String folder : List.of("assets/fonts", "fonts")) {
            Path directory = projectDir.resolve(folder);
            if (Files.isDirectory(directory)) {
                try (Stream<Path> files = Files.list(directory)) {
                    files.map(Path::toString).filter(f -> f.endsWith(".ttf") || f.endsWith(".otf")).sorted()
                            .forEach(f -> fonts.add(projectDir.relativize(Path.of(f)).toString().replace('\\', '/')));
                } catch (IOException ex) {
                    System.getLogger(SCREEN_NAME).log(System.Logger.Level.WARNING, ex.getMessage());
                }
            }
        }
        VBox card = new VBox();
        card.setSpacing(14.0f);
        card.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        VBox sample = new VBox();
        sample.setSpacing(12.0f);
        sample.addChild(display);
        sample.addChild(interfaceText);
        sample.addChild(dialogue);
        box.setPadding(24.0f);
        box.setPreferredSize(1100.0f, 300.0f);
        box.addChild(sample);
        card.addChild(box);
        card.addChild(badge);
        card.addChild(new TextWidget("Größe"));
        card.addChild(size);
        card.addChild(new TextWidget("Schattenstärke"));
        card.addChild(shadow);
        card.addChild(UiMediaSupport.createActionButton("Nächste Schrift", 260.0f, 40.0f, this::nextPairing));
        card.addChild(UiMediaSupport.createActionButton("Nächster Hintergrund", 260.0f, 40.0f, this::nextBackground));
        card.addChild(UiMediaSupport.createActionButton("Schließen", 260.0f, 40.0f, () -> setVisible(false)));
        Fixed root = new Fixed();
        root.addChildAt(card, 360.0f, 80.0f, 1200.0f, 920.0f);
        setRoot(root);
        refresh();
        setVisible(false);
    }

    void nextPairing() {
        pairing = (pairing + 1) % fonts.size();
        refresh();
    }

    void nextBackground() {
        background = (background + 1) % BACKGROUNDS.length;
        refresh();
    }

    Slider sizeSlider() {
        return size;
    }

    Slider shadowSlider() {
        return shadow;
    }

    String badgeText() {
        return badge.getText();
    }

    /**
     * Stufe für Text mit dunklem Schatten: der Schatten dunkelt den Grund direkt um die Glyphen ab.
     *
     * @param textHex       Schriftfarbe
     * @param backgroundHex Hintergrund
     * @param strength      Schatten von 0 bis 1
     * @param sizePx        Schriftgröße; ab 24 px gelten die Grenzen für große Schrift
     * @return Stufe
     */
    static Level level(String textHex, String backgroundHex, float strength, float sizePx) {
        double ratio = ThemePalette.contrastRatio(textHex, darkened(backgroundHex, strength * 0.5f));
        boolean large = sizePx >= 24.0f;
        if (ratio >= (large ? 4.5 : 7.0)) {
            return Level.AAA;
        }
        return ratio >= (large ? 3.0 : 4.5) ? Level.AA : Level.FAIL;
    }

    private static String darkened(String hex, float amount) {
        int rgb = Integer.parseInt(hex.substring(1, 7), 16);
        int r = Math.round((rgb >> 16) * (1.0f - amount));
        int g = Math.round((rgb >> 8 & 0xFF) * (1.0f - amount));
        int b = Math.round((rgb & 0xFF) * (1.0f - amount));
        return String.format(java.util.Locale.ROOT, "#%02x%02x%02x", r, g, b);
    }

    void refresh() {
        String font = fonts.get(pairing);
        String open = font.isEmpty() ? "" : "{font=" + font + "}";
        String close = font.isEmpty() ? "" : "{/font}";
        float px = size.getValue();
        display.setText(open + "Kapitel 1: Der Schleier" + close);
        display.setFontSize(px * 1.6f);
        interfaceText.setText("Speichern · Laden · Einstellungen");
        interfaceText.setFontSize(px * 0.85f);
        dialogue.setText(open + "Lena: Hörst du das? So sieht der Dialog aus." + close);
        dialogue.setFontSize(px);
        for (TextWidget line : List.of(display, interfaceText, dialogue)) {
            line.setColorHex(ThemePalette.TEXT_PRIMARY);
            line.setDropShadow(shadow.getValue() > 0.0f);
        }
        String ground = BACKGROUNDS[background][1];
        box.setBackgroundColorHex(ground);
        badge.setText(BACKGROUNDS[background][0] + " · " + (font.isEmpty() ? "Standardschrift" : font) + " · WCAG "
                + level(ThemePalette.TEXT_PRIMARY, ground, shadow.getValue(), px));
    }
}
