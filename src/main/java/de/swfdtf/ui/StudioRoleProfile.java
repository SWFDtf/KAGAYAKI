package de.swfdtf.ui;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Produktionsrollen im Studio ({@code #1333}): ausgeblendete Docking-Panels, standardmäßig aktive Linter-Regeln und
 * bevorzugte Befehle der Command-Palette.
 */
public enum StudioRoleProfile {
    /** Autorinnen und Autoren. */
    WRITER(Set.of("shader", "profiler", "frame_graph", "gpu"),
            Set.of("MISSING_JUMP_TARGET", "MISSING_CALL_TARGET", "MISSING_MENU_TARGET",
                    "INCOMPLETE_TRANSLATION_COVERAGE", "ICU_SYNTAX_ERROR"),
            List.of("story", "dialog", "label", "text", "translation", "character", "script", "flow")),
    /** Grafik. */
    ARTIST(Set.of("profiler", "debugger"),
            Set.of("MISSING_ASSET", "HIGH_POLY_MESH"),
            List.of("asset", "image", "scene", "animation", "color", "shader")),
    /** Technik. */
    ENGINEER(Set.of(),
            Set.of("JAVA_COMPILE_ERROR", "BLOCKING_CALL_IN_JAVA_BLOCK", "DUPLICATE_DEFINITION", "MISSING_ASSET"),
            List.of("build", "debug", "profil", "shader", "lint")),
    /** Qualitätssicherung. */
    QA(Set.of("shader"),
            Set.of("MISSING_JUMP_TARGET", "MISSING_ASSET", "MATCH_MISSING_DEFAULT", "DEPRECATED_LABEL_TARGET",
                    "INCOMPLETE_TRANSLATION_COVERAGE"),
            List.of("test", "lint", "replay", "debug", "report"));

    private final Set<String> hiddenPanels;
    private final Set<String> lintRules;
    private final List<String> keywords;

    StudioRoleProfile(Set<String> hiddenPanels, Set<String> lintRules, List<String> keywords) {
        this.hiddenPanels = hiddenPanels;
        this.lintRules = lintRules;
        this.keywords = keywords;
    }

    /**
     * Liefert die ausgeblendeten Panel-IDs.
     *
     * @return IDs
     */
    public Set<String> hiddenPanels() {
        return hiddenPanels;
    }

    /**
     * Liefert die standardmäßig aktiven Linter-Regel-Codes.
     *
     * @return Codes
     */
    public Set<String> lintRules() {
        return lintRules;
    }

    /**
     * Priorität eines Befehls: früher genannte Stichworte zählen mehr.
     *
     * @param commandName Anzeigename
     * @return {@code 0} ohne Bezug zur Rolle
     */
    public int priority(String commandName) {
        String lower = commandName.toLowerCase(Locale.ROOT);
        for (int i = 0; i < keywords.size(); i++) {
            if (lower.contains(keywords.get(i))) {
                return keywords.size() - i;
            }
        }
        return 0;
    }

    /**
     * Wendet die Rolle auf Arbeitsfläche und Palette an.
     *
     * @param workspace  Docking-Arbeitsfläche
     * @param fullLayout Layout mit allen Panels als JSON ({@link DockLayoutEngine#toJson()})
     * @param palette    Befehlspalette
     */
    public void apply(DockWorkspace workspace, String fullLayout, MultiModeCommandPalette palette) {
        DockLayoutEngine dock = DockLayoutEngine.fromJson(fullLayout);
        for (String panel : hiddenPanels) {
            dock.removePanel(panel);
        }
        workspace.setDock(dock);
        palette.setPriority(entry -> priority(entry.name()));
    }
}
