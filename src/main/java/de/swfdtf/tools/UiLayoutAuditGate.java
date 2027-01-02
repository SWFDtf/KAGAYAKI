package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.AboutScreen;
import de.swfdtf.ui.AchievementsScreen;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.Checkbox;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.ControlsScreen;
import de.swfdtf.ui.EndingsTreeScreen;
import de.swfdtf.ui.GalleryScreen;
import de.swfdtf.ui.HistoryLogScreen;
import de.swfdtf.ui.ImageButton;
import de.swfdtf.ui.InputOverlayScreen;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.MusicRoomScreen;
import de.swfdtf.ui.NvlDialogueScreen;
import de.swfdtf.ui.PreferencesScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.SaveLoadScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.SelectBox;
import de.swfdtf.ui.Slider;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ToggleSwitch;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * UI-Layout-Overlap- und Text-Truncation-Detektor über Auflösungen und Sprachen ({@code #3261}).
 *
 * <p>Durchläuft registrierte oder eingebaute UI-Screens in 720p ({@code 1280×720}), 1080p
 * ({@code 1920×1080}), 4K ({@code 3840×2160}) sowie Ultrawide ({@code 2560×1080}) und allen fünf
 * eingebauten Sprachen ({@code deutsch}, {@code english}, {@code french}, {@code spanish},
 * {@code japanese}). Prüft Bounding-Boxes auf Geschwister-Überlappungen ({@link FindingKind#WIDGET_OVERLAP})
 * und abgeschnittene Button-/Label-Texte ({@link FindingKind#LABEL_TRUNCATION}).</p>
 */
public final class UiLayoutAuditGate {

    /**
     * Zu prüfende Zielauflösung.
     *
     * @param name   Bezeichnung
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     */
    public record Resolution(String name, int width, int height) {
    }

    /** Art eines Layout-Befunds. */
    public enum FindingKind {
        /** Zwei sichtbare Geschwister-Widgets überlappen sich. */
        WIDGET_OVERLAP,
        /** Ein Label-Text überschreitet die Innenfläche seines Widgets. */
        LABEL_TRUNCATION
    }

    /**
     * Einzelner Layout-Befund.
     *
     * @param kind       Befundart
     * @param screenName betroffener Screen-Name
     * @param resolution geprüfte Auflösung
     * @param language   geprüfte Sprache
     * @param widgetPath Widget-Pfad im Baum
     * @param message    Beschreibung mit Koordinaten/Maßen
     */
    public record Finding(
            FindingKind kind,
            String screenName,
            String resolution,
            String language,
            String widgetPath,
            String message
    ) {
        /** Validiert Pflichtfelder. */
        public Finding {
            Objects.requireNonNull(kind, "kind must not be null");
            screenName = screenName != null ? screenName : "";
            resolution = resolution != null ? resolution : "";
            language = language != null ? language : "";
            widgetPath = widgetPath != null ? widgetPath : "";
            message = message != null ? message : "";
        }
    }

    /**
     * Aggregierter Prüfbericht.
     *
     * @param screensChecked     Anzahl geprüfter Screens
     * @param resolutionsChecked Anzahl geprüfter Auflösungen
     * @param languagesChecked   Anzahl geprüfter Sprachen
     * @param findings           alle Befunde
     */
    public record Report(
            int screensChecked,
            int resolutionsChecked,
            int languagesChecked,
            List<Finding> findings
    ) {
        /** Defensiv kopierter Listenkonstruktor. */
        public Report {
            findings = findings != null ? List.copyOf(findings) : List.of();
        }

        /**
         * Anzahl festgestellter Widget-Überlappungen.
         *
         * @return Überlappungsanzahl
         */
        public int overlapCount() {
            return (int) findings.stream().filter(f -> f.kind() == FindingKind.WIDGET_OVERLAP).count();
        }

        /**
         * Anzahl abgeschnittener Labels.
         *
         * @return Trunkierungsanzahl
         */
        public int truncationCount() {
            return (int) findings.stream().filter(f -> f.kind() == FindingKind.LABEL_TRUNCATION).count();
        }

        /**
         * Liefert {@code true}, wenn null unbeabsichtigte Widget-Überlappungen gefunden wurden.
         *
         * @return {@code true} bei 0 Überlappungen
         */
        public boolean hasZeroOverlaps() {
            return overlapCount() == 0;
        }

        /**
         * Formatiert eine kompakte Ergebniszeile.
         *
         * @return lesbare Kennzahlenzeile
         */
        public String formatSummary() {
            return String.format(
                    Locale.ROOT,
                    "screens=%d resolutions=%d languages=%d overlaps=%d truncations=%d",
                    screensChecked, resolutionsChecked, languagesChecked, overlapCount(), truncationCount());
        }
    }

    /** Standardauflösungen: 720p, 1080p, 4K und 21:9-Ultrawide. */
    public static final List<Resolution> STANDARD_RESOLUTIONS = List.of(
            new Resolution("720p", 1280, 720),
            new Resolution("1080p", 1920, 1080),
            new Resolution("4K", 3840, 2160),
            new Resolution("Ultrawide", 2560, 1080)
    );

    /** Alle fünf eingebauten Sprachen aus {@code UiTranslations}. */
    public static final List<String> STANDARD_LANGUAGES = List.of(
            "deutsch", "english", "french", "spanish", "japanese"
    );

    private static final float OVERLAP_EPSILON = 1.0f;
    private static final float TEXT_EPSILON = 1.0f;
    private static final float LINE_SPACING = 1.1f;
    private static final String TEXT_COLOR = "#f0f6fc";

    private UiLayoutAuditGate() {
    }

    /**
     * Erzeugt die 15 eingebauten Standard-Screens für eine {@link ScriptSession}.
     *
     * @param session aktive Skript-Sitzung
     * @param manager UI-Screen-Manager
     * @return unveränderliche Liste der Screens
     */
    public static List<Screen> buildStandardScreens(ScriptSession session, ScreenManager manager) {
        Objects.requireNonNull(session, "session must not be null");
        Objects.requireNonNull(manager, "manager must not be null");
        return List.of(
                new MainMenuScreen(session, manager),
                new SaveLoadScreen(session, manager),
                new PreferencesScreen(session, manager),
                new ControlsScreen(manager),
                new AboutScreen(session, manager),
                new HistoryLogScreen(session, manager),
                new GalleryScreen(session, manager),
                new MusicRoomScreen(session, manager),
                new EndingsTreeScreen(session, manager),
                new AchievementsScreen(session, manager),
                new AdvDialogueScreen(session, manager),
                new NvlDialogueScreen(session),
                new QuickMenuScreen(session, manager),
                new ChoiceMenuScreen(session),
                new InputOverlayScreen(session)
        );
    }

    /**
     * Prüft alle eingebauten UI-Screens eines Projektverzeichnisses über alle
     * {@link #STANDARD_RESOLUTIONS} und {@link #STANDARD_LANGUAGES}.
     *
     * @param projectDir Projektverzeichnis
     * @return {@link Report}
     * @throws IOException wenn Projektdateien nicht gelesen werden können
     */
    public static Report auditProject(Path projectDir) throws IOException {
        Objects.requireNonNull(projectDir, "projectDir must not be null");
        Path root = projectDir.toAbsolutePath().normalize();
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build());
        api.getLogger().setConsoleOutputEnabled(false);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(root), api);
        ScreenManager manager = new ScreenManager();
        List<Screen> screens = buildStandardScreens(session, manager);
        return audit(screens, STANDARD_RESOLUTIONS, STANDARD_LANGUAGES, session);
    }

    /**
     * Prüft eine gegebene Liste von Screens über Auflösungen und Sprachen.
     *
     * @param screens     zu prüfende Screens
     * @param resolutions Zielauflösungen
     * @param languages   Sprachkennungen
     * @param session     optionale {@link ScriptSession} zum Live-Sprachwechsel (darf {@code null} sein)
     * @return {@link Report}
     */
    public static Report audit(
            List<Screen> screens,
            List<Resolution> resolutions,
            List<String> languages,
            ScriptSession session
    ) {
        Objects.requireNonNull(screens, "screens must not be null");
        Objects.requireNonNull(resolutions, "resolutions must not be null");
        Objects.requireNonNull(languages, "languages must not be null");
        List<Finding> findings = new ArrayList<>();
        try (FontManager fonts = new FontManager()) {
            for (String language : languages) {
                if (session != null) {
                    session.getLocalizationManager().setLanguage(language);
                }
                for (Resolution res : resolutions) {
                    for (Screen screen : screens) {
                        if (screen == null || screen.getRoot() == null) {
                            continue;
                        }
                        screen.onShow();
                        screen.layout(res.width(), res.height());
                        walk(screen.getName(), res.name(), language, screen.getRoot(),
                                segment(screen.getRoot(), 0), fonts, findings);
                    }
                }
            }
        }
        return new Report(screens.size(), resolutions.size(), languages.size(), findings);
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [<projectDir>]} (Standard: {@code demo/project}, sonst temporäre {@code FULL_DEMO})
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} bei 0 Überlappungen, {@code 1} bei Überlappungen, {@code 2} bei Fehlern
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        Path tempDir = null;
        try {
            if (args != null && args.length > 1) {
                err.println("Aufruf: UiLayoutAuditGate [<projectDir>]");
                return 2;
            }
            Path projectDir;
            if (args != null && args.length == 1) {
                projectDir = Path.of(args[0]);
            } else if (Files.isDirectory(Path.of("demo/project"))) {
                projectDir = Path.of("demo/project");
            } else {
                tempDir = Files.createTempDirectory("kagayaki-ui-audit-");
                projectDir = OfficialTemplateCatalog.materialize(
                        ProjectTemplateGenerator.TemplateType.FULL_DEMO, tempDir.resolve("demo"));
            }
            Report report = auditProject(projectDir);
            out.println("UiLayoutAuditGate: " + report.formatSummary());
            for (Finding f : report.findings()) {
                out.println("[" + f.kind() + "] " + f.screenName() + " " + f.resolution()
                        + " " + f.language() + " " + f.widgetPath() + ": " + f.message());
            }
            return report.hasZeroOverlaps() ? 0 : 1;
        } catch (IOException | RuntimeException ex) {
            err.println("UiLayoutAuditGate fehlgeschlagen: " + ex.getMessage());
            return 2;
        } finally {
            if (tempDir != null) {
                deleteRecursively(tempDir);
            }
        }
    }

    /**
     * Startpunkt für den Gradle-Task {@code uiLayoutAudit}.
     *
     * @param args CLI-Argumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static void walk(
            String screenName,
            String resolution,
            String language,
            UiNode node,
            String path,
            FontManager fonts,
            List<Finding> findings
    ) {
        if (!node.isVisible()) {
            return;
        }
        checkLabelTruncation(screenName, resolution, language, node, path, fonts, findings);

        List<UiNode> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            UiNode a = children.get(i);
            if (!a.isVisible()) {
                continue;
            }
            if (isAuditedWidget(a)) {
                for (int j = i + 1; j < children.size(); j++) {
                    UiNode b = children.get(j);
                    if (b.isVisible() && isAuditedWidget(b) && overlaps(a.getBounds(), b.getBounds())) {
                        findings.add(new Finding(
                                FindingKind.WIDGET_OVERLAP,
                                screenName,
                                resolution,
                                language,
                                path + "/" + segment(a, i),
                                String.format(Locale.ROOT, "%s überlappt %s",
                                        segment(a, i), segment(b, j))));
                    }
                }
            }
            walk(screenName, resolution, language, a, path + "/" + segment(a, i), fonts, findings);
        }
    }

    private static void checkLabelTruncation(
            String screenName,
            String resolution,
            String language,
            UiNode node,
            String path,
            FontManager fonts,
            List<Finding> findings
    ) {
        if (node instanceof TextButton button) {
            String text = button.getText();
            if (text == null || text.isEmpty()) {
                return;
            }
            Rect2f content = button.getContentBounds();
            if (content.width() <= 0.0f) {
                return;
            }
            StyledTextLayout layout = StyledTextLayout.layout(
                    TextTagParser.parse(text), fonts, Float.POSITIVE_INFINITY,
                    button.getFontSize(), LINE_SPACING, TEXT_COLOR, false);
            if (layout.getTotalWidth() > content.width() + TEXT_EPSILON) {
                findings.add(new Finding(
                        FindingKind.LABEL_TRUNCATION,
                        screenName,
                        resolution,
                        language,
                        path,
                        String.format(Locale.ROOT, "Button '%s' Textbreite %.1f > %.1f",
                                text, layout.getTotalWidth(), content.width())));
            }
        } else if (node instanceof TextWidget widget) {
            String text = widget.getText();
            if (text == null || text.isEmpty()) {
                return;
            }
            Rect2f content = widget.getContentBounds();
            if (content.width() <= 0.0f || content.height() <= 0.0f) {
                return;
            }
            StyledTextLayout layout = StyledTextLayout.layout(
                    TextTagParser.parse(text), fonts, content.width(),
                    widget.getFontSize(), LINE_SPACING, TEXT_COLOR, false);
            if (layout.getLines().size() > 1 && layout.getTotalHeight() > content.height() + TEXT_EPSILON) {
                findings.add(new Finding(
                        FindingKind.LABEL_TRUNCATION,
                        screenName,
                        resolution,
                        language,
                        path,
                        String.format(Locale.ROOT, "Label '%s' Texthöhe %.1f > %.1f",
                                text, layout.getTotalHeight(), content.height())));
            }
        }
    }

    private static boolean isAuditedWidget(UiNode node) {
        return node instanceof TextButton
                || node instanceof ImageButton
                || node instanceof TextWidget
                || node instanceof Slider
                || node instanceof TextInput
                || node instanceof Checkbox
                || node instanceof ToggleSwitch
                || node instanceof SelectBox;
    }

    private static boolean overlaps(Rect2f a, Rect2f b) {
        float ox = Math.min(a.right(), b.right()) - Math.max(a.x(), b.x());
        float oy = Math.min(a.bottom(), b.bottom()) - Math.max(a.y(), b.y());
        return ox > OVERLAP_EPSILON && oy > OVERLAP_EPSILON;
    }

    private static String segment(UiNode node, int index) {
        String id = node.getId();
        if (id != null && !id.isEmpty()) {
            return id;
        }
        return node.getClass().getSimpleName() + "[" + index + "]";
    }

    private static void deleteRecursively(Path root) {
        try (var stream = Files.walk(root)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // Best-effort Cleanup.
                }
            });
        } catch (IOException ignored) {
            // Best-effort Cleanup.
        }
    }
}
