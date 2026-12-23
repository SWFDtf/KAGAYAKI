package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Neues-Projekt-Assistent mit Vorlagen für Kinetic-Novel und Hybrid-Spiel ({@code #5379}). Der Assistent
 * erzeugt die Projekte über {@link OfficialTemplateCatalog}; der Editor-Dialog in IntelliJ und VSCode fehlt noch.
 *
 * <p>Dating-Sim hat im {@link ProjectTemplateGenerator} keine Vorlage und steht deshalb in
 * {@link #UNAVAILABLE}. Kinetic-Novel wird auf die Starter-Visual-Novel abgebildet.</p>
 */
public final class ProjectTemplateWizard {

    /**
     * Auswählbare Vorlage im Assistenten.
     *
     * @param label    Anzeigename
     * @param template Generator-Vorlage
     */
    public record Preset(String label, ProjectTemplateGenerator.TemplateType template) {

        /**
         * Prüft, dass Anzeigename und Vorlage gesetzt sind.
         *
         * @param label    Anzeigename
         * @param template Vorlage
         */
        public Preset {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(template, "template");
        }
    }

    /** Vorlagen, die der Assistent anbietet. */
    public static final List<Preset> PRESETS = List.of(
            new Preset("Kinetic-Novel", ProjectTemplateGenerator.TemplateType.STARTER),
            new Preset("Hybrid-Spiel", ProjectTemplateGenerator.TemplateType.HYBRID_3D_EXPLORATION));

    /** Vorlagen aus der Vorgabe ohne Generator-Unterstützung. */
    public static final List<String> UNAVAILABLE = List.of("Dating-Sim");

    private ProjectTemplateWizard() {
    }

    /**
     * Legt ein Projekt aus einer Vorlage an.
     *
     * @param preset    gewählte Vorlage
     * @param targetDir Zielverzeichnis
     * @return Projekt-Wurzel
     * @throws IOException wenn Dateien nicht geschrieben werden können
     */
    public static Path create(Preset preset, Path targetDir) throws IOException {
        Objects.requireNonNull(preset, "preset");
        return OfficialTemplateCatalog.materialize(preset.template(), targetDir);
    }
}
