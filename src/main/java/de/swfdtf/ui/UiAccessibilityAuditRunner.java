package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Automatisierter WCAG- und Touch-Target-Auditor für Screens ({@code #1851}).
 *
 * <p>Nach einem kopflosen Layoutlauf prüft {@link #audit(Screen, Options)} jeden sichtbaren Knoten auf drei
 * Regeln: {@link #RULE_TOUCH_TARGET} (interaktive Widgets mindestens {@code 44 x 44 dp}),
 * {@link #RULE_CONTRAST} (WCAG-2.1-AA-Kontrast von Text gegen den zusammengesetzten Hintergrund: {@code 4,5:1},
 * großer Text ab {@code 24 px} {@code 3:1}; deaktivierte Widgets sind ausgenommen) und
 * {@link #RULE_NAME} (Screenreader-Name laut {@code PlatformAccessibilityBridge}; kein Name = kritisch, nur die
 * Widget-ID als Name = Warnung). Jeder Befund trägt den Widget-Pfad
 * {@code screen/Klasse[Index]#id/...}. Textfarben aus Text-Tags ({@code {color=…}}) werden nicht ausgewertet.</p>
 *
 * <p>CLI: {@code UiAccessibilityAuditRunner --project <Ordner> [--out <audit.json>] [--screens a,b]
 * [--no-builtin] [--dp-scale 1.0] [--width 1920] [--height 1080]}. Geprüft werden die {@code screen}-Definitionen
 * des Projekts und die eingebauten Screens. Exit-Code {@code 0} ohne kritische Verstöße, {@code 1} bei
 * mindestens einem kritischen Verstoß, {@code 2} bei Aufruf- oder Ladefehlern. Das JSON wird in jedem Fall
 * geschrieben.</p>
 */
public final class UiAccessibilityAuditRunner {

    /** Regel-ID: Mindestgröße interaktiver Widgets. */
    public static final String RULE_TOUCH_TARGET = "MIN_TOUCH_TARGET";

    /** Regel-ID: Textkontrast. */
    public static final String RULE_CONTRAST = "TEXT_CONTRAST";

    /** Regel-ID: Screenreader-Beschreibung. */
    public static final String RULE_NAME = "SCREEN_READER_NAME";

    /** Mindestgröße einer Berührungsfläche in dp. */
    public static final float MIN_TOUCH_DP = 44.0f;

    /** Ab dieser Schriftgröße (px) gilt der Schwellwert für großen Text. */
    public static final float LARGE_TEXT_PX = 24.0f;

    private static final double LARGE_TEXT_CONTRAST = 3.0;

    private static final Set<AccessibilityRole> INTERACTIVE = EnumSet.of(AccessibilityRole.BUTTON,
            AccessibilityRole.CHECKBOX, AccessibilityRole.SLIDER, AccessibilityRole.TEXT_FIELD,
            AccessibilityRole.COMBO_BOX);

    /** Schwere eines Befunds. */
    public enum Severity {
        /** Verstoß, der den CLI-Lauf scheitern lässt. */
        CRITICAL,
        /** Hinweis ohne Einfluss auf den Exit-Code. */
        WARNING
    }

    /**
     * Prüfeinstellungen.
     *
     * @param width   logische Breite des Layoutlaufs
     * @param height  logische Höhe des Layoutlaufs
     * @param dpScale Layoutpixel je dp ({@code > 0})
     */
    public record Options(float width, float height, float dpScale) {

        /** Standard: {@code 1920 x 1080}, ein Pixel je dp. */
        public static final Options DEFAULT = new Options(1920.0f, 1080.0f, 1.0f);

        /**
         * Validiert die Werte.
         *
         * @param width   Breite
         * @param height  Höhe
         * @param dpScale Pixel je dp
         */
        public Options {
            if (!(width > 0.0f) || !(height > 0.0f) || !(dpScale > 0.0f)) {
                throw new IllegalArgumentException("Breite, Höhe und dpScale müssen positiv sein");
            }
        }
    }

    /**
     * Ein Verstoß.
     *
     * @param rule     Regel-ID
     * @param severity Schwere
     * @param screen   Screen-Name
     * @param path     Widget-Pfad {@code screen/Klasse[Index]#id/...}
     * @param message  Beschreibung
     * @param measured gemessener Wert (dp bzw. Kontrastverhältnis, {@code 0} bei Namensregel)
     * @param required geforderter Wert
     */
    public record Finding(String rule, Severity severity, String screen, String path, String message,
                          double measured, double required) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param options  verwendete Einstellungen
     * @param screens  geprüfte Screens
     * @param skipped  nicht aufgebaute Screens mit Grund
     * @param widgets  Anzahl geprüfter sichtbarer Knoten
     * @param findings Befunde in Baumreihenfolge
     */
    public record Report(Options options, List<String> screens, Map<String, String> skipped, int widgets,
                         List<Finding> findings) {

        /**
         * Zählt kritische Befunde.
         *
         * @return Anzahl
         */
        public long criticalCount() {
            return findings.stream().filter(f -> f.severity() == Severity.CRITICAL).count();
        }

        /**
         * Serialisiert den Bericht.
         *
         * @return formatiertes JSON
         */
        public String toJson() {
            Map<String, Object> root = new LinkedHashMap<>();
            root.put("tool", "UiAccessibilityAuditRunner");
            Map<String, Object> viewport = new LinkedHashMap<>();
            viewport.put("width", options.width());
            viewport.put("height", options.height());
            viewport.put("dpScale", options.dpScale());
            root.put("viewport", viewport);
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("screens", screens.size());
            summary.put("widgets", widgets);
            summary.put("critical", criticalCount());
            summary.put("warnings", findings.size() - criticalCount());
            root.put("summary", summary);
            root.put("screens", screens);
            root.put("skipped", skipped);
            List<Map<String, Object>> list = new ArrayList<>();
            for (Finding f : findings) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("rule", f.rule());
                entry.put("severity", f.severity().name());
                entry.put("screen", f.screen());
                entry.put("path", f.path());
                entry.put("message", f.message());
                entry.put("measured", f.measured());
                entry.put("required", f.required());
                list.add(entry);
            }
            root.put("findings", list);
            Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
            return gson.toJson(root);
        }
    }

    private UiAccessibilityAuditRunner() {
    }

    /**
     * Prüft einen Screen nach einem kopflosen Layoutlauf bei {@code options.width() x options.height()}.
     *
     * @param screen  Screen (wird gelayoutet)
     * @param options Einstellungen
     * @return Bericht mit genau diesem Screen
     */
    public static Report audit(Screen screen, Options options) {
        return audit(List.of(screen), Map.of(), options);
    }

    /**
     * Prüft mehrere Screens.
     *
     * @param screens Screens (werden gelayoutet)
     * @param skipped bereits bekannte, nicht aufgebaute Screens mit Grund
     * @param options Einstellungen
     * @return Bericht
     */
    public static Report audit(List<Screen> screens, Map<String, String> skipped, Options options) {
        List<Finding> findings = new ArrayList<>();
        List<String> names = new ArrayList<>();
        int[] widgets = {0};
        for (Screen screen : screens) {
            names.add(screen.getName());
            if (screen.getRoot() == null) {
                continue;
            }
            screen.layout(options.width(), options.height());
            visit(screen.getName(), screen.getRoot(), screen.getName(), new ArrayList<>(), options, findings,
                    widgets);
        }
        return new Report(options, names, Map.copyOf(skipped), widgets[0], findings);
    }

    private static void visit(String screen, UiNode node, String parentPath, List<UiNode> ancestors,
            Options options, List<Finding> findings, int[] widgets) {
        if (!node.isVisible()) {
            return;
        }
        UiNode parent = ancestors.isEmpty() ? null : ancestors.get(ancestors.size() - 1);
        String path = parentPath + "/" + segment(node, parent);
        widgets[0]++;
        checkNode(screen, node, path, ancestors, options, findings);
        ancestors.add(node);
        for (UiNode child : node.getChildren()) {
            visit(screen, child, path, ancestors, options, findings, widgets);
        }
        ancestors.remove(ancestors.size() - 1);
    }

    private static String segment(UiNode node, UiNode parent) {
        int index = 0;
        if (parent != null) {
            for (UiNode sibling : parent.getChildren()) {
                if (sibling == node) {
                    break;
                }
                if (sibling.getClass() == node.getClass()) {
                    index++;
                }
            }
        }
        String id = node.getId();
        return node.getClass().getSimpleName() + "[" + index + "]" + (id == null || id.isBlank() ? "" : "#" + id);
    }

    private static void checkNode(String screen, UiNode node, String path, List<UiNode> ancestors,
            Options options, List<Finding> findings) {
        AccessibilityRole role = PlatformAccessibilityBridge.roleOf(node);
        if (role != null && INTERACTIVE.contains(role)) {
            float wDp = node.getBounds().width() / options.dpScale();
            float hDp = node.getBounds().height() / options.dpScale();
            if (wDp < MIN_TOUCH_DP || hDp < MIN_TOUCH_DP) {
                findings.add(new Finding(RULE_TOUCH_TARGET, Severity.CRITICAL, screen, path,
                        String.format(Locale.ROOT, "Berührungsfläche %.1f x %.1f dp, gefordert mindestens %.0f x %.0f",
                                wDp, hDp, MIN_TOUCH_DP, MIN_TOUCH_DP), Math.min(wDp, hDp), MIN_TOUCH_DP));
            }
            String name = PlatformAccessibilityBridge.nameOf(node);
            if (name == null || name.isBlank()) {
                findings.add(new Finding(RULE_NAME, Severity.CRITICAL, screen, path,
                        "Kein Screenreader-Name (Beschriftung, Tooltip oder ID fehlt)", 0.0, 0.0));
            } else if (name.equals(node.getId())) {
                findings.add(new Finding(RULE_NAME, Severity.WARNING, screen, path,
                        "Screenreader-Name stammt nur aus der Widget-ID: " + name, 0.0, 0.0));
            }
        }
        checkContrast(screen, node, path, ancestors, findings);
    }

    private static void checkContrast(String screen, UiNode node, String path, List<UiNode> ancestors,
            List<Finding> findings) {
        String text;
        String foreground;
        float size;
        String ownBackground = null;
        if (node instanceof TextWidget widget) {
            text = widget.getText();
            foreground = widget.getColorHex();
            size = widget.getFontSize();
        } else if (node instanceof TextButton button) {
            if (!button.isEnabled()) {
                return;
            }
            text = button.getText();
            foreground = button.getCurrentTextColorHex();
            size = button.getFontSize();
            ownBackground = button.getBackgroundColorHex() != null ? button.getBackgroundColorHex()
                    : button.getCurrentSurfaceColorHex();
        } else {
            return;
        }
        if (text == null || text.isBlank() || foreground == null) {
            return;
        }
        float[] bg = {0.0f, 0.0f, 0.0f, 1.0f};
        float[] canvas = ThemePalette.straightRgba(ThemePalette.CANVAS_BG);
        System.arraycopy(canvas, 0, bg, 0, 3);
        float alpha = 1.0f;
        for (UiNode ancestor : ancestors) {
            if (ancestor.getBackgroundColorHex() != null) {
                composite(bg, ThemePalette.straightRgba(ancestor.getBackgroundColorHex()), ancestor.getAlpha());
            }
            alpha *= ancestor.getAlpha();
        }
        if (node.getBackgroundColorHex() != null && !(node instanceof TextButton)) {
            composite(bg, ThemePalette.straightRgba(node.getBackgroundColorHex()), node.getAlpha());
        }
        if (ownBackground != null) {
            composite(bg, ThemePalette.straightRgba(ownBackground), node.getAlpha());
        }
        float[] fg = ThemePalette.straightRgba(foreground);
        float[] fgOver = {bg[0], bg[1], bg[2], 1.0f};
        composite(fgOver, fg, alpha * node.getAlpha());
        double ratio = ThemePalette.contrastRatio(toHex(fgOver), toHex(bg));
        double required = size >= LARGE_TEXT_PX ? LARGE_TEXT_CONTRAST : ThemePalette.WCAG_AA_NORMAL_CONTRAST;
        if (ratio < required) {
            findings.add(new Finding(RULE_CONTRAST, Severity.CRITICAL, screen, path,
                    String.format(Locale.ROOT, "Kontrast %.2f:1 (%s gegen %s), gefordert mindestens %.1f:1",
                            ratio, toHex(fgOver), toHex(bg), required), ratio, required));
        }
    }

    /** Legt {@code src} mit Deckkraft {@code alpha * src[3]} über {@code dst} (Alpha von {@code dst} bleibt 1). */
    private static void composite(float[] dst, float[] src, float alpha) {
        float a = Math.clamp(src[3] * alpha, 0.0f, 1.0f);
        for (int i = 0; i < 3; i++) {
            dst[i] = src[i] * a + dst[i] * (1.0f - a);
        }
    }

    private static String toHex(float[] rgb) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", Math.round(rgb[0] * 255.0f), Math.round(rgb[1] * 255.0f),
                Math.round(rgb[2] * 255.0f));
    }

    /**
     * CLI-Einstiegspunkt; beendet die JVM mit dem Exit-Code von {@link #run(String[], PrintStream, PrintStream)}.
     *
     * @param args Argumente, siehe Klassenbeschreibung
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Führt einen CLI-Lauf aus, ohne die JVM zu beenden.
     *
     * @param args Argumente, siehe Klassenbeschreibung
     * @param out  Ausgabe für Zusammenfassung und (ohne {@code --out}) das JSON
     * @param err  Ausgabe für Fehlermeldungen
     * @return {@code 0} ohne kritische Verstöße, {@code 1} bei kritischen Verstößen, {@code 2} bei Fehlern
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Path project = null;
        Path outFile = null;
        Set<String> filter = null;
        boolean builtin = true;
        float width = Options.DEFAULT.width();
        float height = Options.DEFAULT.height();
        float dp = Options.DEFAULT.dpScale();
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--project" -> project = Path.of(args[++i]);
                    case "--out" -> outFile = Path.of(args[++i]);
                    case "--screens" -> filter = Set.of(args[++i].split(","));
                    case "--no-builtin" -> builtin = false;
                    case "--dp-scale" -> dp = Float.parseFloat(args[++i]);
                    case "--width" -> width = Float.parseFloat(args[++i]);
                    case "--height" -> height = Float.parseFloat(args[++i]);
                    default -> throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                }
            }
            if (project == null) {
                throw new IllegalArgumentException("--project <Ordner> fehlt");
            }
            Options options = new Options(width, height, dp);
            Map<String, String> skipped = new LinkedHashMap<>();
            List<Screen> screens = loadScreens(project, builtin, filter, skipped);
            Report report = audit(screens, skipped, options);
            String json = report.toJson();
            if (outFile != null) {
                Path parent = outFile.toAbsolutePath().getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.writeString(outFile, json, StandardCharsets.UTF_8);
            } else {
                out.println(json);
            }
            out.printf(Locale.ROOT, "UI-Audit: %d Screens, %d Widgets, %d kritisch, %d Warnungen%n",
                    report.screens().size(), report.widgets(), report.criticalCount(),
                    report.findings().size() - report.criticalCount());
            return report.criticalCount() > 0 ? 1 : 0;
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException | IOException ex) {
            err.println("UI-Audit fehlgeschlagen: " + ex.getMessage());
            return 2;
        }
    }

    private static List<Screen> loadScreens(Path project, boolean builtin, Set<String> filter,
            Map<String, String> skipped) throws IOException {
        VJavaAst.ProjectAst ast = ProjectScanner.scan(project);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        if (ast.descriptor() != null) {
            api.setProjectDescriptor(ast.descriptor());
        }
        ScriptSession session = new ScriptSession(ast, api);
        ScreenManager manager = new ScreenManager();
        List<Screen> screens = new ArrayList<>();
        for (VJavaAst.ScreenDef def : ast.screens().values()) {
            add(screens, skipped, filter, def.name(), () -> ScreenAstBuilder.build(def, session.getRuntime(),
                    ignored -> { }));
        }
        if (builtin) {
            add(screens, skipped, filter, MainMenuScreen.SCREEN_NAME, () -> new MainMenuScreen(session, manager));
            add(screens, skipped, filter, SaveLoadScreen.SCREEN_NAME, () -> new SaveLoadScreen(session, manager));
            add(screens, skipped, filter, PreferencesScreen.SCREEN_NAME,
                    () -> new PreferencesScreen(session, manager));
            add(screens, skipped, filter, ControlsScreen.SCREEN_NAME, () -> new ControlsScreen(manager));
            add(screens, skipped, filter, AboutScreen.SCREEN_NAME, () -> new AboutScreen(session, manager));
            add(screens, skipped, filter, ChoiceMenuScreen.SCREEN_NAME, () -> new ChoiceMenuScreen(session));
            add(screens, skipped, filter, QuickMenuScreen.SCREEN_NAME, () -> new QuickMenuScreen(session, manager));
        }
        return screens;
    }

    private static void add(List<Screen> screens, Map<String, String> skipped, Set<String> filter, String name,
            Supplier<Screen> factory) {
        if (filter != null && !filter.contains(name)) {
            return;
        }
        try {
            Screen screen = factory.get();
            screen.onShow();
            screens.add(screen);
        } catch (RuntimeException ex) {
            skipped.put(name, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }
}
