package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Manages reusable user-authored project templates and generates structured template preview
 * cards with feature badges for the Studio "Neues Projekt" hub ({@code #0117}, {@code #0147}).
 */
public final class UserTemplateRepository {

    /**
     * Visual preview card metadata shown in the New Project Hub ({@code #0147}).
     *
     * @param templateId     unique template identifier or directory path
     * @param displayName    card display title
     * @param summary        short description of included starter systems
     * @param badges         feature badge labels (e.g., {@code Main Menu}, {@code Save/Load}, {@code WASD})
     * @param accentColorHex procedural preview swatch hex color
     * @param userDefined    {@code true} for custom user templates saved via {@link #saveAsTemplate}
     */
    public record TemplatePreviewCard(
            String templateId,
            String displayName,
            String summary,
            List<String> badges,
            String accentColorHex,
            boolean userDefined
    ) {
    }

    private final Path templatesRoot;
    private final ProjectRefactorService refactorService = new ProjectRefactorService();

    /**
     * Creates a user template repository stored under {@code templatesRoot}.
     *
     * @param templatesRoot directory storing custom user templates
     */
    public UserTemplateRepository(Path templatesRoot) {
        this.templatesRoot = Objects.requireNonNull(templatesRoot, "templatesRoot must not be null")
                .toAbsolutePath().normalize();
    }

    /**
     * Saves an existing project directory as a named custom user template ({@code #0117}).
     *
     * @param sourceProjectDir existing source project directory
     * @param templateName     display/directory name for the template
     * @return path to the stored custom template directory
     * @throws IOException if copying fails
     */
    public Path saveAsTemplate(Path sourceProjectDir, String templateName) throws IOException {
        Objects.requireNonNull(templateName, "templateName must not be null");
        String safeName = templateName.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        if (safeName.isBlank()) {
            throw new IllegalArgumentException("templateName must not be blank");
        }
        Files.createDirectories(templatesRoot);
        Path target = templatesRoot.resolve(safeName).normalize();
        refactorService.duplicateProject(sourceProjectDir, target);
        return target;
    }

    /**
     * Instantiates a saved custom user template into {@code destinationDir} ({@code #0117}).
     *
     * @param templateDir    custom template directory
     * @param destinationDir target directory for the newly created project
     * @return number of files copied
     * @throws IOException if copying fails
     */
    public int createProjectFromTemplate(Path templateDir, Path destinationDir) throws IOException {
        return refactorService.duplicateProject(templateDir, destinationDir);
    }

    /**
     * Returns preview cards for all built-in templates plus every custom user template stored
     * inside this repository ({@code #0117}, {@code #0147}).
     *
     * @return immutable list of {@link TemplatePreviewCard} descriptors
     * @throws IOException if directory inspection fails
     */
    public List<TemplatePreviewCard> listAllPreviewCards() throws IOException {
        List<TemplatePreviewCard> cards = new ArrayList<>();
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.FULL_DEMO));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.ACTION_ADVENTURE_2D));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.HYBRID_3D_EXPLORATION));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.HYBRID_3D_MYSTERY));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.NVL_LITERARY));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.TUTORIAL_5_MIN));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.SANDBOX_2D_LAB));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.TOP_DOWN_RPG));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.TURN_TACTICS));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.DETECTIVE_BOARD));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.ACTION_PLATFORMER_2D));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.COOP_LOCAL_ONLINE));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.CARD_DECKBUILDER));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.FARMING_LIFE_SIM));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.STARTER));
        cards.add(builtInPreview(ProjectTemplateGenerator.TemplateType.MINIMAL));

        if (Files.isDirectory(templatesRoot)) {
            try (var stream = Files.list(templatesRoot)) {
                for (Path dir : stream.filter(Files::isDirectory).sorted().toList()) {
                    String name = dir.getFileName().toString();
                    cards.add(new TemplatePreviewCard(
                            dir.toString(),
                            name,
                            "Benutzerdefinierte Vorlage aus Workspace (" + name + ")",
                            List.of("User Template", "Custom Assets"),
                            "#f0883e",
                            true
                    ));
                }
            }
        }
        return List.copyOf(cards);
    }

    /**
     * Returns the visual preview card for a built-in {@link ProjectTemplateGenerator.TemplateType} ({@code #0147}).
     *
     * @param type built-in template preset
     * @return {@link TemplatePreviewCard} metadata
     */
    public static TemplatePreviewCard builtInPreview(ProjectTemplateGenerator.TemplateType type) {
        Objects.requireNonNull(type, "type must not be null");
        return switch (type) {
            case FULL_DEMO -> new TemplatePreviewCard(
                    "FULL_DEMO",
                    "Vollständige Demo-Vorlage",
                    "Main Menu + Version, 6 Save/Load Slots + QuickSave, DE/EN i18n & WASD-Arena.",
                    List.of("Main Menu", "Save/Load", "DE/EN i18n", "WASD + Physik"),
                    "#388bfd",
                    false
            );
            case ACTION_ADVENTURE_2D -> new TemplatePreviewCard(
                    "ACTION_ADVENTURE_2D",
                    "Action-Adventure 2D",
                    "WASD-Steuerung, bewegliche Plattformen, Trigger-Zonen & Java-Inventar.",
                    List.of("WASD", "Plattformen", "Trigger-Zonen", "DE/EN"),
                    "#3fb950",
                    false
            );
            case HYBRID_3D_EXPLORATION -> new TemplatePreviewCard(
                    "HYBRID_3D_EXPLORATION",
                    "3D-Erkundung Hybrid",
                    "3D-Kamera & WASD3D, OBJ-Halle, Material-Styles, Nebel & 2D-Dialog-Overlay.",
                    List.of("3D Pipeline", "WASD3D", "OBJ + PBR/Toon", "Hybrid HUD"),
                    "#a371f7",
                    false
            );
            case STARTER -> new TemplatePreviewCard(
                    "STARTER",
                    "Klassischer Starter",
                    "Ausgewogene Visual-Novel-Vorlage mit Dialogverzweigung und Sound-Cues.",
                    List.of("Visual Novel", "Choices", "Audio"),
                    "#58a6ff",
                    false
            );
            case HYBRID_3D_MYSTERY -> new TemplatePreviewCard(
                    "HYBRID_3D_MYSTERY",
                    "3D-Mystery & Verhör",
                    "Begehbare 3D-Szene mit Indizien-Untersuchung und ADV-Verhören.",
                    List.of("3D", "Mystery", "WASD3D", "Choices"),
                    "#d29922",
                    false
            );
            case NVL_LITERARY -> new TemplatePreviewCard(
                    "NVL_LITERARY",
                    "Literarische NVL-Vorlage",
                    "Vollbild-NVL-Erzählung mit Epigraphen und ruhiger Text-Inszenierung.",
                    List.of("NVL", "Literatur", "Epigraph"),
                    "#bc8cff",
                    false
            );
            case TUTORIAL_5_MIN -> new TemplatePreviewCard(
                    "TUTORIAL_5_MIN",
                    "vJava in 5 Minuten",
                    "Interaktives Einsteiger-Tutorial für say, show, move, WASD & Java-Blöcke.",
                    List.of("Tutorial", "WASD", "Java"),
                    "#58a6ff",
                    false
            );
            case SANDBOX_2D_LAB -> new TemplatePreviewCard(
                    "SANDBOX_2D_LAB",
                    "2D-Sandbox-Labor",
                    "Offener 2D-Raum mit Spieler-Sprite, Physik und Trigger-Stern für DSL-Tests.",
                    List.of("Sandbox", "WASD", "Physik"),
                    "#3fb950",
                    false
            );
            case TOP_DOWN_RPG -> new TemplatePreviewCard(
                    "TOP_DOWN_RPG",
                    "Top-Down-RPG",
                    "Dorf mit NPCs, Quest-Log, Inventar und Portal ins Dungeon.",
                    List.of("RPG", "Tilemap", "Quest-Log", "Inventar"),
                    "#f0883e",
                    false
            );
            case TURN_TACTICS -> new TemplatePreviewCard(
                    "TURN_TACTICS",
                    "Rundenbasierte Taktik",
                    "12x12-Schlachtfeld mit 3 Heldenklassen, Höhenstufen, AP und Gegner-KI.",
                    List.of("Taktik", "12x12 Grid", "Höhenstufen", "KI"),
                    "#58a6ff",
                    false
            );
            case DETECTIVE_BOARD -> new TemplatePreviewCard(
                    "DETECTIVE_BOARD",
                    "Detektiv-Pinnwand",
                    "Kriminalfall mit Tatort-Hotspots, 10 Indizien, Verhören und Pinnwand.",
                    List.of("Detektiv", "Hotspots", "10 Indizien", "Pinnwand"),
                    "#d29922",
                    false
            );
            case ACTION_PLATFORMER_2D -> new TemplatePreviewCard(
                    "ACTION_PLATFORMER_2D",
                    "2D-Action-Platformer",
                    "Side-Scrolling mit 3 Gegnertypen, Checkpoints, Plattformen und Endgegner.",
                    List.of("Platformer", "Bewegliche Plattformen", "Checkpoints", "Boss"),
                    "#3fb950",
                    false
            );
            case COOP_LOCAL_ONLINE -> new TemplatePreviewCard(
                    "COOP_LOCAL_ONLINE",
                    "Zwei-Spieler-Koop",
                    "Gemeinsames Schalter- und Tor-Rätsel im lokalen Splitscreen oder per Loopback-Session.",
                    List.of("Koop", "Splitscreen", "Loopback", "Lobby"),
                    "#58a6ff",
                    false
            );
            case CARD_DECKBUILDER -> new TemplatePreviewCard(
                    "CARD_DECKBUILDER",
                    "Karten-Deckbuilder",
                    "18 Starter-Karten, 3 Gegner-Begegnungen, Pfad-Auswahlkarte, Kartenshop und Bosskampf.",
                    List.of("Deckbuilder", "18 Karten", "Map", "Shop & Boss"),
                    "#bc8cff",
                    false
            );
            case FARMING_LIFE_SIM -> new TemplatePreviewCard(
                    "FARMING_LIFE_SIM",
                    "Farming-Life-Sim",
                    "24 Bodenfelder, 3 Saatgutsorten, Gießkanne, Versandkiste und zwei NPC-Tagespläne.",
                    List.of("Farming", "24 Felder", "Tagesrhythmus", "2 NPCs"),
                    "#3fb950",
                    false
            );
            case MINIMAL -> new TemplatePreviewCard(
                    "MINIMAL",
                    "Minimal-Vorlage",
                    "Schlankes Grundgerüst mit Start-Label und HUD-Badge für schnelle Prototypen.",
                    List.of("Minimal", "Fast Start"),
                    "#8b949e",
                    false
            );
        };
    }
}
