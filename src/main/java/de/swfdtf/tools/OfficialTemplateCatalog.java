package de.swfdtf.tools;

import de.swfdtf.core.EngineVersion;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Katalog der offiziellen Vorlagen mit ihren Template-Manifest-v2-Deklarationen ({@code #3022}). Jede
 * {@link ProjectTemplateGenerator.TemplateType} erhält Genre, DSL-Module, Input-Maps und Asset-Budgets;
 * {@link #materialize(ProjectTemplateGenerator.TemplateType, Path)} erzeugt die Vorlage samt
 * {@code template.vjava.json}.
 */
public final class OfficialTemplateCatalog {

    /** Gesamtbudget je offizieller Vorlage (4 MiB; generierte Vorlagen liegen deutlich unter 2 MB). */
    public static final long TOTAL_BUDGET = 4L * 1024 * 1024;

    private OfficialTemplateCatalog() {
    }

    /**
     * Liefert die Manifeste aller offiziellen Vorlagen in Enum-Reihenfolge.
     *
     * @return Manifeste
     */
    public static List<TemplateManifest> all() {
        List<TemplateManifest> out = new ArrayList<>();
        for (ProjectTemplateGenerator.TemplateType type : ProjectTemplateGenerator.TemplateType.values()) {
            out.add(manifestFor(type));
        }
        return out;
    }

    /**
     * Liefert das Manifest einer offiziellen Vorlage.
     *
     * @param type Vorlagentyp
     * @return Manifest v2
     */
    public static TemplateManifest manifestFor(ProjectTemplateGenerator.TemplateType type) {
        String id = type.name().toLowerCase(Locale.ROOT);
        return switch (type) {
            case FULL_DEMO -> manifest(id, "Vollständige Demo", "visual_novel", true, "dialogue", "physics");
            case STARTER -> manifest(id, "Starter-Visual-Novel", "visual_novel", false, "dialogue");
            case MINIMAL -> manifest(id, "Minimales Projekt", "visual_novel", false, "dialogue");
            case ACTION_ADVENTURE_2D -> manifest(id, "2D-Action-Adventure", "action_adventure", true,
                    "dialogue", "physics");
            case HYBRID_3D_EXPLORATION -> manifest(id, "3D-Erkundung", "exploration_3d", true,
                    "dialogue", "render3d");
            case HYBRID_3D_MYSTERY -> manifest(id, "3D-Mystery-Verhör", "mystery", true,
                    "dialogue", "evidence", "render3d");
            case NVL_LITERARY -> manifest(id, "Literarischer NVL-Roman", "visual_novel", false, "dialogue");
            case TUTORIAL_5_MIN -> manifest(id, "Fünf-Minuten-Tutorial", "tutorial", true, "dialogue", "physics");
            case SANDBOX_2D_LAB -> manifest(id, "2D-Sandbox-Labor", "sandbox", true, "dialogue", "physics", "grid");
            case TOP_DOWN_RPG -> manifest(id, "Top-Down-RPG", "rpg", true, "dialogue", "party");
            case TURN_TACTICS -> manifest(id, "Rundenbasierte Taktik", "tactics", true, "dialogue", "grid");
            case DETECTIVE_BOARD -> manifest(id, "Detektiv-Pinnwand", "detective", false, "dialogue", "evidence");
            case ACTION_PLATFORMER_2D -> manifest(id, "2D-Action-Platformer", "platformer", true,
                    "dialogue", "physics");
            case COOP_LOCAL_ONLINE -> manifest(id, "Zwei-Spieler-Koop", "coop", true, "dialogue", "netcode");
            case CARD_DECKBUILDER -> manifest(id, "Karten-Deckbuilder", "deckbuilder", false, "dialogue", "cards");
            case FARMING_LIFE_SIM -> manifest(id, "Farming-Life-Sim", "farming", true, "dialogue", "farming");
        };
    }

    /**
     * Erzeugt eine offizielle Vorlage in {@code targetDir} und schreibt ihr Manifest.
     *
     * @param type      Vorlagentyp
     * @param targetDir Zielverzeichnis
     * @return Projekt-Wurzel
     * @throws IOException bei Schreibfehlern
     */
    public static Path materialize(ProjectTemplateGenerator.TemplateType type, Path targetDir) throws IOException {
        TemplateManifest manifest = manifestFor(type);
        String renderMode = manifest.modules().contains("render3d") ? "3D" : "2D";
        Path root = ProjectTemplateGenerator.generate(targetDir, manifest.name(), renderMode, type);
        manifest.writeTo(root);
        return root;
    }

    private static TemplateManifest manifest(String id, String name, String genre, boolean movement,
                                             String... modules) {
        SortedMap<String, List<String>> inputs = new TreeMap<>();
        inputs.put("advance", List.of("ENTER", "SPACE", "MOUSE_LEFT"));
        inputs.put("menu", List.of("ESCAPE"));
        inputs.put("rollback", List.of("PAGE_UP"));
        if (movement) {
            inputs.put("move_up", List.of("W", "UP"));
            inputs.put("move_down", List.of("S", "DOWN"));
            inputs.put("move_left", List.of("A", "LEFT"));
            inputs.put("move_right", List.of("D", "RIGHT"));
            inputs.put("interact", List.of("E"));
        }
        return new TemplateManifest(TemplateManifest.SCHEMA_ID, id, name, EngineVersion.VERSION, genre,
                List.of(modules), inputs,
                new TemplateManifest.AssetBudget(TOTAL_BUDGET, 3L * 1024 * 1024, 3L * 1024 * 1024, 256),
                new TemplateManifest.BotProfile(3023L, 3000));
    }
}
